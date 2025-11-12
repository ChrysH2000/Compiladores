package cf;

import java.util.*;

public class Parser {
    private final List<Token> tokens;
    private int pos = 0;

    public Parser(List<Token> tokens) { this.tokens = tokens; }

    private Token peek() { return tokens.get(pos); }
    private Token previous() { return tokens.get(pos-1); }
    private boolean match(TokenType... types) {
        for (TokenType t: types) if (peek().type == t) { pos++; return true; }
        return false;
    }
    private Token consume(TokenType type, String msg) {
        if (peek().type == type) return tokens.get(pos++);
        throw new RuntimeException(msg + " Got: " + peek());
    }
    private boolean isAtEnd(){ return peek().type == TokenType.EOF; }

    public List<Stmt> parse() {
        List<Stmt> program = new ArrayList<>();
        while (!isAtEnd()) {
            program.add(declarationOrStmt());
        }
        return program;
    }

    private Stmt declarationOrStmt() {
        if (match(TokenType.INTEIRO, TokenType.LOGICO, TokenType.CARACTERE)) {
            Token t = previous();
            Type ty = switch (t.type) {
                case INTEIRO -> Type.INTEIRO;
                case LOGICO -> Type.LOGICO;
                default -> Type.CARACTERE;
            };
            List<Pair<String, Expr>> vars = new ArrayList<>();
            // lista de variaveis: ident <- expr (comma separated) ;
            do {
                Token ident = consume(TokenType.IDENT, "Esperado identificador após tipo");
                String name = (String)ident.literal;
                Expr init = null;
                if (match(TokenType.ASSIGN)) { init = expression(); }
                vars.add(new Pair<>(name, init));
            } while (match(TokenType.COMMA));
            consume(TokenType.SEMI, "Esperado ';' ao final da declaração");
            return new Stmt.VarDecl(ty, vars);
        } else {
            return statement();
        }
    }

    private Stmt statement() {
        if (match(TokenType.ENQUANTO)) return whileStmt();
        if (match(TokenType.SE)) return ifStmt();
        if (match(TokenType.PARA)) return forStmt();
        if (match(TokenType.IMPRIMIR)) return printStmt();
        // assignment or block
        if (match(TokenType.LBRACE)) {
            List<Stmt> list = new ArrayList<>();
            while (!match(TokenType.RBRACE)) {
                list.add(declarationOrStmt());
            }
            return new Stmt.Block(list);
        }
        // assignment: ident <- expr ;
        if (peek().type == TokenType.IDENT && tokens.get(pos+1).type == TokenType.ASSIGN) {
            Token id = consume(TokenType.IDENT, "ident");
            consume(TokenType.ASSIGN, "esperado '<-'");
            Expr e = expression();
            consume(TokenType.SEMI, "Esperado ';' após atribuição");
            return new Stmt.Assign((String)id.literal, e);
        }
        throw new RuntimeException("Statement inválido próximo de: " + peek());
    }

    private Stmt whileStmt() {
        Expr cond = expression();
        consume(TokenType.LBRACE, "Esperado '{' após condição do 'enquanto'");
        List<Stmt> body = new ArrayList<>();
        while (!match(TokenType.RBRACE)) {
            body.add(declarationOrStmt());
        }
        return new Stmt.While(cond, body);
    }

    private Stmt ifStmt() {
        Expr cond = expression();
        consume(TokenType.LBRACE, "Esperado '{' após condição do 'se'");
        List<Stmt> thenB = new ArrayList<>();
        while (!match(TokenType.RBRACE)) thenB.add(declarationOrStmt());
        List<Stmt> elseB = null;
        if (match(TokenType.SENAO)) {
            consume(TokenType.LBRACE, "Esperado '{' após 'senao'");
            elseB = new ArrayList<>();
            while (!match(TokenType.RBRACE)) elseB.add(declarationOrStmt());
        }
        return new Stmt.If(cond, thenB, elseB);
    }

    private Stmt forStmt() {
        // Exemplo aceito: Para i em (1, n, 1)
        Token var = consume(TokenType.IDENT, "Esperado identificador após 'Para'.");
        consume(TokenType.IDENT, "Esperado 'em' após variável do 'Para'."); // consome 'em'
        consume(TokenType.LPAREN, "Esperado '(' após 'em'.");

        Expr start = expression(); // valor inicial
        consume(TokenType.COMMA, "Esperado ',' após expressão inicial.");
        Expr end = expression();   // valor final
        consume(TokenType.COMMA, "Esperado ',' após expressão final.");
        Expr step = expression();  // incremento
        consume(TokenType.RPAREN, "Esperado ')' após expressões do 'Para'.");

        consume(TokenType.LBRACE, "Esperado '{' após cabeçalho do 'Para'.");

        List<Stmt> body = new ArrayList<>();
        while (!match(TokenType.RBRACE)) {
            body.add(declarationOrStmt());
        }

        return new Stmt.For((String) var.literal, start, end, step, body);
    }


    private Stmt printStmt() {
        // Imprimir ( expr ( + expr )* ) ;
        // aqui parser já consumiu IMPRIMIR token; permitir parênteses opcionais
        List<Expr> args = new ArrayList<>();
        if (match(TokenType.LPAREN)) {
            args.add(expression());
            while (match(TokenType.PLUS)) {
                args.add(expression());
            }
            consume(TokenType.RPAREN, "Esperado ')' em Imprimir");
        } else {
            // fallback: Imprimir expr;
            args.add(expression());
        }
        consume(TokenType.SEMI, "Esperado ';' após Imprimir");
        return new Stmt.Print(args);
    }

    // EXPRESSIONS: precedence climbing via methods
    private Expr expression() { return logicalOr(); }
    private Expr logicalOr() {
        Expr e = logicalAnd();
        while (match(TokenType.OR)) {
            Token op = previous(); Expr right = logicalAnd();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr logicalAnd() {
        Expr e = equality();
        while (match(TokenType.AND)) {
            Token op = previous(); Expr right = equality();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr equality() {
        Expr e = relational();
        while (match(TokenType.EQ, TokenType.NEQ)) {
            Token op = previous(); Expr right = relational();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr relational() {
        Expr e = term();
        while (match(TokenType.GT, TokenType.LT, TokenType.GE, TokenType.LE)) {
            Token op = previous(); Expr right = term();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr term() {
        Expr e = factor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token op = previous(); Expr right = factor();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr factor() {
        Expr e = power();
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.MOD)) {
            Token op = previous(); Expr right = power();
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr power() {
        Expr e = unary();
        if (match(TokenType.POW)) {
            Token op = previous(); Expr right = power(); // right-assoc
            e = new Expr.Binary(e, op, right);
        }
        return e;
    }
    private Expr unary() {
        if (match(TokenType.MINUS)) {
            Token op = previous(); Expr right = unary();
            return new Expr.Unary(op, right);
        }
        return primary();
    }
    private Expr primary() {
        if (match(TokenType.NUMBER)) return new Expr.Literal(previous().literal);
        if (match(TokenType.STRING)) return new Expr.Literal(previous().literal);
        if (match(TokenType.VERDADE)) return new Expr.Literal(previous().literal);
        if (match(TokenType.MENTIRA)) return new Expr.Literal(previous().literal);
        if (match(TokenType.IDENT)) return new Expr.Var((String)previous().literal);
        if (match(TokenType.LPAREN)) {
            Expr e = expression();
            consume(TokenType.RPAREN, "Esperado )");
            return e;
        }
        throw new RuntimeException("Expressão inválida em " + peek());
    }
}

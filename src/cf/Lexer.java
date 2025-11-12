package cf;

import java.util.*;

public class Lexer {
    private final String src;
    private final int length;
    private int pos = 0;
    private int line = 1;

    public Lexer(String src) {
        this.src = src;
        this.length = src.length();
    }

    private char peek() { return pos < length ? src.charAt(pos) : '\0'; }
    private char peekNext() { return pos+1 < length ? src.charAt(pos+1) : '\0'; }
    private char advance() { return pos < length ? src.charAt(pos++) : '\0'; }
    private boolean match(char c) {
        if (peek() == c) { pos++; return true; }
        return false;
    }
    private void skipWhitespace() {
        while (true) {
            char c = peek();
            if (c == '\0') return;
            if (c == ' ' || c == '\r' || c == '\t') { advance(); continue; }
            if (c == '\n') { line++; advance(); continue; }
            break;
        }
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (true) {
            skipWhitespace();
            if (pos >= length) { tokens.add(new Token(TokenType.EOF, "", null, line)); break; }
            char c = advance();

            // comentários
            if (c == '$') {
                if (peek() == '$') { // comentário bloco $$ ... $$
                    advance(); // consumir segundo $
                    while (!(peek() == '$' && peekNext() == '$')) {
                        if (peek() == '\0') throw new RuntimeException("Comentário de bloco não fechado (linha " + line + ")");
                        if (peek() == '\n') line++;
                        advance();
                    }
                    advance(); advance(); // consumir $$
                    continue;
                } else {
                    // comentário linha até \n
                    while (peek() != '\n' && peek() != '\0') advance();
                    continue;
                }
            }

            // strings
            if (c == '"') {
                StringBuilder sb = new StringBuilder();
                while (peek() != '"' && peek() != '\0') {
                    if (peek() == '\n') line++;
                    sb.append(advance());
                }
                if (peek() == '\0') throw new RuntimeException("String não fechada (linha " + line + ")");
                advance(); // consumir "
                tokens.add(new Token(TokenType.STRING, sb.toString(), sb.toString(), line));
                continue;
            }

            // números
            if (Character.isDigit(c)) {
                StringBuilder sb = new StringBuilder().append(c);
                while (Character.isDigit(peek())) sb.append(advance());
                tokens.add(new Token(TokenType.NUMBER, sb.toString(), Integer.parseInt(sb.toString()), line));
                continue;
            }

            // identificadores (somente letras)
            if (Character.isLetter(c)) {
                StringBuilder sb = new StringBuilder().append(c);
                while (Character.isLetter(peek())) sb.append(advance());
                String raw = sb.toString();
                String up = raw.toUpperCase();
                switch (up) {
                    case "INTEIRO": tokens.add(new Token(TokenType.INTEIRO, raw, null, line)); break;
                    case "LOGICO": tokens.add(new Token(TokenType.LOGICO, raw, null, line)); break;
                    case "CARACTERE": tokens.add(new Token(TokenType.CARACTERE, raw, null, line)); break;
                    case "ENQUANTO": tokens.add(new Token(TokenType.ENQUANTO, raw, null, line)); break;
                    case "SE": tokens.add(new Token(TokenType.SE, raw, null, line)); break;
                    case "SENAO": tokens.add(new Token(TokenType.SENAO, raw, null, line)); break;
                    case "PARA": tokens.add(new Token(TokenType.PARA, raw, null, line)); break;
                    case "IMPRIMIR": tokens.add(new Token(TokenType.IMPRIMIR, raw, null, line)); break;
                    case "VERDADE": tokens.add(new Token(TokenType.VERDADE, raw, (byte)0xFF, line)); break;
                    case "MENTIRA": tokens.add(new Token(TokenType.MENTIRA, raw, (byte)0x00, line)); break;
                    default: tokens.add(new Token(TokenType.IDENT, raw.toLowerCase(), raw.toLowerCase(), line));
                }
                continue;
            }

            // símbolos e operadores
            switch (c) {
                case '+': tokens.add(new Token(TokenType.PLUS, "+", null, line)); break;
                case '-': tokens.add(new Token(TokenType.MINUS, "-", null, line)); break;
                case '*':
                    if (peek() == '*') { advance(); tokens.add(new Token(TokenType.POW, "**", null, line)); }
                    else tokens.add(new Token(TokenType.STAR, "*", null, line));
                    break;
                case '/': tokens.add(new Token(TokenType.SLASH, "/", null, line)); break;
                case '%': tokens.add(new Token(TokenType.MOD, "%", null, line)); break;
                case ';': tokens.add(new Token(TokenType.SEMI, ";", null, line)); break;
                case '{': tokens.add(new Token(TokenType.LBRACE, "{", null, line)); break;
                case '}': tokens.add(new Token(TokenType.RBRACE, "}", null, line)); break;
                case '(' : tokens.add(new Token(TokenType.LPAREN, "(", null, line)); break;
                case ')' : tokens.add(new Token(TokenType.RPAREN, ")", null, line)); break;
                case ',' : tokens.add(new Token(TokenType.COMMA, ",", null, line)); break;
                case '=': tokens.add(new Token(TokenType.EQ, "=", null, line)); break;
                case '&': tokens.add(new Token(TokenType.AND, "&", null, line)); break;
                case '^': tokens.add(new Token(TokenType.OR, "^", null, line)); break;
                case '<':
                    if (peek() == '>') { advance(); tokens.add(new Token(TokenType.NEQ, "<>", null, line)); }
                    else if (peek() == '=') { advance(); tokens.add(new Token(TokenType.LE, "<=", null, line)); }
                    else if (peek() == '-') { advance(); tokens.add(new Token(TokenType.ASSIGN, "<-", null, line)); }
                    else tokens.add(new Token(TokenType.LT, "<", null, line));
                    break;
                case '>':
                    if (peek() == '=') { advance(); tokens.add(new Token(TokenType.GE, ">=", null, line)); }
                    else tokens.add(new Token(TokenType.GT, ">", null, line));
                    break;
                default:
                    throw new RuntimeException("Caractere inesperado '" + c + "' na linha " + line);
            }
        }
        return tokens;
    }
}

package cf;

import java.util.*;

public class SemanticAnalyzer {
    private final SymbolTable sym = new SymbolTable();

    public SymbolTable analyze(List<Stmt> program) {
        for (Stmt s : program) walkStmt(s);
        return sym;
    }

    private void walkStmt(Stmt s) {
        if (s instanceof Stmt.VarDecl vd) {
            for (Pair<String, Expr> p : vd.vars) {
                sym.declare(p.a, vd.type);
                if (p.b != null) {
                    Type exprType = inferType(p.b);
                    if (!typeCompatible(vd.type, exprType)) {
                        throw new RuntimeException("Tipo incompatível na inicialização de " + p.a + ": esperado " + vd.type + " mas recebeu " + exprType);
                    }
                }
            }
        } else if (s instanceof Stmt.Assign a) {
            SymbolTable.VarInfo v = sym.get(a.name);
            if (v == null) throw new RuntimeException("Variável não declarada: " + a.name);
            Type t = inferType(a.expr);
            if (!typeCompatible(v.type, t)) throw new RuntimeException("Atribuição inválida em " + a.name);
        } else if (s instanceof Stmt.Block b) {
            for (Stmt st : b.stmts) walkStmt(st);
        } else if (s instanceof Stmt.While w) {
            Type t = inferType(w.cond);
            if (t != Type.LOGICO) throw new RuntimeException("Condição do Enquanto não é lógica");
            for (Stmt st : w.body) walkStmt(st);
        } else if (s instanceof Stmt.If i) {
            Type t = inferType(i.cond);
            if (t != Type.LOGICO) throw new RuntimeException("Condição do Se não é lógica");
            for (Stmt st : i.thenBranch) walkStmt(st);
            if (i.elseBranch != null) for (Stmt st : i.elseBranch) walkStmt(st);
        } else if (s instanceof Stmt.For f) {
            SymbolTable.VarInfo vi = sym.get(f.var);
            if (vi == null) throw new RuntimeException("Variável de Para não declarada: " + f.var);
            if (inferType(f.start) != Type.INTEIRO || inferType(f.end) != Type.INTEIRO || inferType(f.step) != Type.INTEIRO)
                throw new RuntimeException("Para exige expressões inteiras");
            for (Stmt st : f.body) walkStmt(st);
        } else if (s instanceof Stmt.Print p) {
            for (Expr e : p.args) inferType(e);
        } else {
            // outros casos
        }
    }

    private Type inferType(Expr e) {
        if (e instanceof Expr.Literal lit) {
            if (lit.value instanceof Integer) return Type.INTEIRO;
            if (lit.value instanceof String) return Type.STRING;
            if (lit.value instanceof Byte) return Type.LOGICO;
        } else if (e instanceof Expr.Var v) {
            SymbolTable.VarInfo vi = sym.get(v.name);
            if (vi == null) throw new RuntimeException("Variável não declarada: " + v.name);
            return vi.type;
        } else if (e instanceof Expr.Binary b) {
            Type L = inferType(b.left);
            Type R = inferType(b.right);
            TokenType op = b.op.type;
            if (op == TokenType.PLUS || op == TokenType.MINUS || op == TokenType.STAR ||
                    op == TokenType.SLASH || op == TokenType.MOD || op == TokenType.POW) {
                if (L == Type.INTEIRO && R == Type.INTEIRO) return Type.INTEIRO;
                if (op == TokenType.PLUS && (L == Type.STRING || R == Type.STRING)) return Type.STRING;
                throw new RuntimeException("Operação aritmética exige inteiros");
            }
            if (op == TokenType.EQ || op == TokenType.NEQ || op == TokenType.GT ||
                    op == TokenType.LT || op == TokenType.GE || op == TokenType.LE) {
                return Type.LOGICO;
            }
            if (op == TokenType.AND || op == TokenType.OR) {
                return Type.LOGICO;
            }
        } else if (e instanceof Expr.Unary u) {
            return inferType(u.expr);
        }
        return Type.UNKNOWN;
    }

    private boolean typeCompatible(Type target, Type exprType) {
        if (target == exprType) return true;
        if (target == Type.STRING && exprType == Type.INTEIRO) return true; // conversão para concatenação
        return false;
    }

    // ✅ Adicionado: getter público para o SymbolTable
    public SymbolTable getSymbolTable() {
        return sym;
    }
}

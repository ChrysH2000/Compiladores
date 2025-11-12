package cf;

import java.util.*;

public class CodeGenerator {
    private final SymbolTable sym;
    private final List<String> code = new ArrayList<>();
    private final List<String> data = new ArrayList<>();
    private int labelCounter = 0;

    public CodeGenerator(SymbolTable sym) { this.sym = sym; }

    public List<String> generate(List<Stmt> program) {
        code.clear(); data.clear();
        for (Stmt s : program) genStmt(s);
        code.add("HALT");
        List<String> out = new ArrayList<>();
        out.addAll(code);
        if (!data.isEmpty()) {
            out.add("; DATA");
            out.addAll(data);
        }
        return out;
    }

    private void genStmt(Stmt s) {
        if (s instanceof Stmt.VarDecl vd) {
            for (Pair<String, Expr> p : vd.vars) {
                SymbolTable.VarInfo v = sym.get(p.a);
                if (p.b != null) {
                    genExpr(p.b);
                    code.add("STORE " + v.offset + " " + v.size);
                } else {
                    if (v.size == 4) {
                        code.add("PUSHI 0");
                        code.add("STORE " + v.offset + " 4");
                    } else {
                        code.add("PUSHB 0");
                        code.add("STORE " + v.offset + " 1");
                    }
                }
            }
        } else if (s instanceof Stmt.Assign a) {
            SymbolTable.VarInfo v = sym.get(a.name);
            genExpr(a.expr);
            code.add("STORE " + v.offset + " " + v.size);
        } else if (s instanceof Stmt.Print p) {
            for (Expr e : p.args) {
                if (e instanceof Expr.Literal lit && lit.value instanceof String) {
                    String label = addDataString((String) lit.value);
                    code.add("PRINT_STR " + label);
                } else {
                    genExpr(e);
                    code.add("PRINT_TOP");
                }
            }
        } else if (s instanceof Stmt.Block b) {
            for (Stmt st : b.stmts) genStmt(st);
        } else if (s instanceof Stmt.While w) {
            String Lstart = label(), Lend = label();
            code.add("LABEL " + Lstart);
            genExpr(w.cond);
            code.add("JZ " + Lend);
            for (Stmt st : w.body) genStmt(st);
            code.add("JMP " + Lstart);
            code.add("LABEL " + Lend);
        } else if (s instanceof Stmt.If i) {
            String Lelse = label(), Lend = label();
            genExpr(i.cond);
            code.add("JZ " + Lelse);
            for (Stmt st : i.thenBranch) genStmt(st);
            code.add("JMP " + Lend);
            code.add("LABEL " + Lelse);
            if (i.elseBranch != null) for (Stmt st : i.elseBranch) genStmt(st);
            code.add("LABEL " + Lend);
        } else if (s instanceof Stmt.For f) {
            // Gerar: var <- start; Ls: cond? JZ Le; body; var = var + step; JMP Ls; LABEL Le
            SymbolTable.VarInfo v = sym.get(f.var);
            // inicializa var com start
            genExpr(f.start);
            code.add("STORE " + v.offset + " " + v.size);

            String Ls = label(), Le = label();
            code.add("LABEL " + Ls);

            // gerar condição de continuação do loop: var <= end (step>0) ou var >= end (step<0)
            genExpr(new Expr.Var(f.var)); // empilha var
            genExpr(f.end);               // empilha end

            Integer stepSign = detectStepSign(f.step);
            if (stepSign == null) {
                // fallback: se não consegue detectar, usa comparação conservadora que encerra cedo (var > end)
                // mas melhor seria tratar dinamicamente (não implementado)
                code.add("GT");
            } else {
                if (stepSign > 0) {
                    // queremos continuar quando var <= end -> push 1 se var <= end
                    code.add("LE");
                } else {
                    // continuar quando var >= end
                    code.add("GE");
                }
            }
            // if condition == 0 -> jump to end
            code.add("JZ " + Le);

            // corpo do loop
            for (Stmt st : f.body) genStmt(st);

            // var = var + step
            genExpr(new Expr.Var(f.var));
            genExpr(f.step);
            code.add("ADD");
            code.add("STORE " + v.offset + " " + v.size);

            code.add("JMP " + Ls);
            code.add("LABEL " + Le);
        } else {
            // noop / outros
        }
    }

    private void genExpr(Expr e) {
        if (e instanceof Expr.Literal lit) {
            Object v = lit.value;
            if (v instanceof Integer) code.add("PUSHI " + v);
            else if (v instanceof String) {
                String lbl = addDataString((String) v);
                code.add("PUSH_STR " + lbl);
            } else if (v instanceof Byte) code.add("PUSHB " + (((Byte) v) & 0xFF));
        } else if (e instanceof Expr.Var vr) {
            SymbolTable.VarInfo vi = sym.get(vr.name);
            code.add("LOAD " + vi.offset + " " + vi.size);
        } else if (e instanceof Expr.Binary bin) {
            genExpr(bin.left);
            genExpr(bin.right);
            switch (bin.op.type) {
                case PLUS -> code.add("ADD");
                case MINUS -> code.add("SUB");
                case STAR -> code.add("MUL");
                case SLASH -> code.add("DIV");
                case MOD -> code.add("MOD");
                case POW -> code.add("POW");
                case EQ -> code.add("EQ");
                case NEQ -> code.add("NEQ");
                case GT -> code.add("GT");
                case LT -> code.add("LT");
                case GE -> code.add("GE");
                case LE -> code.add("LE");
                case AND -> code.add("AND");
                case OR -> code.add("OR");
                default -> throw new RuntimeException("Operador não suportado no CodeGen: " + bin.op);
            }
        } else if (e instanceof Expr.Unary u) {
            // Produz corretamente valor negativo sem instrução NEG (compatível com VM)
            // Estratégia: empilhar 0, empilhar expr, SUB -> 0 - expr = -expr
            if (u.op.type == TokenType.MINUS) {
                code.add("PUSHI 0");
                genExpr(u.expr);
                code.add("SUB");
            } else {
                throw new RuntimeException("Unary op não suportado: " + u.op);
            }
        } else {
            throw new RuntimeException("Expr desconhecida em CodeGen");
        }
    }

    // tenta detectar sinal do step (positivo -> +1, negativo -> -1, null = desconhecido)
    private Integer detectStepSign(Expr step) {
        if (step instanceof Expr.Literal lit && lit.value instanceof Integer val) {
            return Integer.signum(val);
        }
        // passo pode ser uma unary literal, ex: -1 -> Expr.Unary(MINUS, Literal(1))
        if (step instanceof Expr.Unary u && u.op.type == TokenType.MINUS && u.expr instanceof Expr.Literal lit2 && lit2.value instanceof Integer v2) {
            return Integer.signum(- (Integer) v2);
        }
        // não detectou
        return null;
    }

    private String addDataString(String s) {
        String lbl = "STR" + data.size();
        data.add(lbl + " .str \"" + s.replace("\"", "\\\"") + "\"");
        return lbl;
    }

    private String label() { return "L" + (labelCounter++); }
}

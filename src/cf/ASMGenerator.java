package cf;

import java.util.*;

public class ASMGenerator {

    private final SymbolTable sym;
    private final List<String> text = new ArrayList<>();
    private final List<String> data = new ArrayList<>();
    private int labelCounter = 0;

    public ASMGenerator(SymbolTable sym) {
        this.sym = sym;
    }

    public List<String> generate(List<Stmt> program) {
        text.clear();
        data.clear();

        genHeader();

        for (Stmt s : program)
            genStmt(s);

        text.add("    li $v0, 10");
        text.add("    syscall     # exit");

        List<String> out = new ArrayList<>();
        out.add(".data");
        out.addAll(data);

        out.add("\n.text");
        out.addAll(text);

        return out;
    }

    private void genHeader() {
        text.add(".globl main");
        text.add("main:");
    }

    // ========================= STATEMENTS =========================
    private void genStmt(Stmt s) {
        if (s instanceof Stmt.VarDecl vd) {
            for (var p : vd.vars) {
                SymbolTable.VarInfo v = sym.get(p.a);
                data.add(p.a + ": .word 0");

                if (p.b != null) {
                    genExpr(p.b);
                    storeVar(p.a);
                }
            }

        } else if (s instanceof Stmt.Assign a) {
            genExpr(a.expr);
            storeVar(a.name);

        } else if (s instanceof Stmt.Print p) {
            for (var e : p.args)
                genPrintExpr(e);

            laData("NEWLINE", "\n");
            text.add("    la $a0, NEWLINE");
            text.add("    li $v0, 4");
            text.add("    syscall");

        } else if (s instanceof Stmt.Block b) {
            for (Stmt st : b.stmts)
                genStmt(st);

        } else if (s instanceof Stmt.While w) {
            String Lstart = label();
            String Lend = label();

            text.add(Lstart + ":");
            genExpr(w.cond);
            text.add("    beq $t0, $zero, " + Lend);

            for (Stmt st : w.body)
                genStmt(st);

            text.add("    j " + Lstart);
            text.add(Lend + ":");

        } else if (s instanceof Stmt.If i) {
            String Lelse = label();
            String Lend = label();

            genExpr(i.cond);
            text.add("    beq $t0, $zero, " + Lelse);

            for (Stmt st : i.thenBranch)
                genStmt(st);

            text.add("    j " + Lend);
            text.add(Lelse + ":");

            if (i.elseBranch != null)
                for (Stmt st : i.elseBranch)
                    genStmt(st);

            text.add(Lend + ":");

        } else if (s instanceof Stmt.For f) {

            genExpr(f.start);
            text.add("    sw $t0, " + f.var);

            genExpr(f.end);
            text.add("    move $t1, $t0");

            genExpr(f.step);
            text.add("    move $t2, $t0");

            String Lstart = label();
            String Lend = label();

            text.add(Lstart + ":");
            text.add("    lw $t3, " + f.var);

            text.add("    blez $t2, " + Lstart + "_neg");
            text.add("    bgt $t3, $t1, " + Lend);
            text.add("    j " + Lstart + "_body");

            text.add(Lstart + "_neg:");
            text.add("    blt $t3, $t1, " + Lend);

            text.add(Lstart + "_body:");

            for (Stmt st : f.body)
                genStmt(st);

            text.add("    lw $t4, " + f.var);
            text.add("    addu $t4, $t4, $t2");
            text.add("    sw $t4, " + f.var);

            text.add("    j " + Lstart);
            text.add(Lend + ":");
        }
    }

    // ========================= EXPRESSIONS =========================
    private void genExpr(Expr e) {
        if (e instanceof Expr.Literal lit) {

            if (lit.value instanceof Integer i) {
                text.add("    li $t0, " + i);

            } else if (lit.value instanceof Byte b) {
                text.add("    li $t0, " + (b & 0xFF));

            } else if (lit.value instanceof String s) {
                String lbl = addString(s);
                text.add("    la $t0, " + lbl);

            } else throw new RuntimeException("Literal não suportado");

        } else if (e instanceof Expr.Var v) {

            loadVar(v.name);

        } else if (e instanceof Expr.Binary b) {

            genExpr(b.left);
            text.add("    move $t4, $t0");
            genExpr(b.right);

            switch (b.op.type) {

                case PLUS -> text.add("    addu $t0, $t4, $t0");
                case MINUS -> text.add("    subu $t0, $t4, $t0");
                case STAR -> { text.add("    multu $t4, $t0"); text.add("    mflo $t0"); }
                case SLASH -> { text.add("    div $t4, $t0"); text.add("    mflo $t0"); }
                case MOD -> { text.add("    div $t4, $t0"); text.add("    mfhi $t0"); }
                case POW -> genPow();

                case EQ  -> text.add("    seq $t0, $t4, $t0");
                case NEQ -> text.add("    sne $t0, $t4, $t0");
                case GT  -> text.add("    sgt $t0, $t4, $t0");
                case LT  -> text.add("    slt $t0, $t4, $t0");
                case GE  -> text.add("    sge $t0, $t4, $t0");
                case LE  -> text.add("    sle $t0, $t4, $t0");

                // ===================== AND corrigido =====================
                case AND -> {
                    text.add("    sne $t1, $t4, $zero");
                    text.add("    sne $t2, $t0, $zero");
                    text.add("    and $t0, $t1, $t2");
                }

                // ===================== OR corrigido =====================
                case OR -> {
                    text.add("    sne $t1, $t4, $zero");
                    text.add("    sne $t2, $t0, $zero");
                    text.add("    or  $t0, $t1, $t2");
                }

                default -> throw new RuntimeException("Operador MIPS não suportado");
            }

        } else if (e instanceof Expr.Unary u) {

            if (u.op.type == TokenType.MINUS) {
                genExpr(u.expr);
                text.add("    subu $t0, $zero, $t0");
            } else {
                throw new RuntimeException("Unary não suportado");
            }
        }
    }

    // ========================= PRINT =========================
    private void genPrintExpr(Expr e) {

        if (e instanceof Expr.Literal lit && lit.value instanceof String str) {
            String lbl = addString(str);
            text.add("    la $a0, " + lbl);
            text.add("    li $v0, 4");
            text.add("    syscall");

        } else if (e instanceof Expr.Var v) {
            loadVar(v.name);
            text.add("    move $a0, $t0");
            text.add("    li $v0, 1");
            text.add("    syscall");

        } else if (e instanceof Expr.Binary b && b.op.type == TokenType.PLUS) {
            genPrintExpr(b.left);
            genPrintExpr(b.right);

        } else {
            genExpr(e);
            text.add("    move $a0, $t0");
            text.add("    li $v0, 1");
            text.add("    syscall");
        }
    }

    // ========================= LOAD/STORE =========================
    private void loadVar(String name) {
        SymbolTable.VarInfo v = sym.get(name);
        if (v.size == 4)
            text.add("    lw $t0, " + name);
        else
            text.add("    lb $t0, " + name);
    }

    private void storeVar(String name) {
        SymbolTable.VarInfo v = sym.get(name);
        if (v.size == 4)
            text.add("    sw $t0, " + name);
        else
            text.add("    sb $t0, " + name);
    }

    // ========================= HELPERS =========================
    private String addString(String s) {
        String lbl = "STR" + data.size();
        data.add(lbl + ": .asciiz \"" + s.replace("\"", "\\\"") + "\"");
        return lbl;
    }

    private void laData(String name, String value) {
        if (!data.contains(name + ": .asciiz \"" + value + "\""))
            data.add(name + ": .asciiz \"" + value + "\"");
    }

    private String label() {
        return "L" + (labelCounter++);
    }

    private void genPow() {
        String Lstart = label();
        String Lend = label();

        text.add("    move $t2, $t0   # expoente");
        text.add("    move $t3, $t4   # base");
        text.add("    li  $t0, 1      # resultado");

        text.add(Lstart + ":");
        text.add("    ble $t2, $zero, " + Lend);
        text.add("    multu $t0, $t3");
        text.add("    mflo $t0");
        text.add("    subu $t2, $t2, 1");
        text.add("    j " + Lstart);
        text.add(Lend + ":");
    }
}

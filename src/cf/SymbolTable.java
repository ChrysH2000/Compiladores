package cf;

import java.util.*;

public class SymbolTable {
    public static class VarInfo {
        public final String name;
        public final Type type;
        public final int offset;
        public final int size;
        public VarInfo(String name, Type type, int offset, int size){ this.name=name; this.type=type; this.offset=offset; this.size=size; }
    }
    private final Map<String, VarInfo> table = new LinkedHashMap<>();
    private int nextOffset = 0;

    public void declare(String name, Type type) {
        if (!name.matches("^[a-zA-Z]+$")) throw new RuntimeException("Nome inválido de variável: " + name);
        if (table.containsKey(name)) throw new RuntimeException("Variavel já declarada: " + name);
        int size = (type == Type.INTEIRO) ? 4 : 1;
        VarInfo v = new VarInfo(name, type, nextOffset, size);
        table.put(name, v);
        nextOffset += size;
    }
    public VarInfo get(String name) { return table.get(name); }
    public Collection<VarInfo> all() { return table.values(); }
    public int totalSize() { return nextOffset; }
}


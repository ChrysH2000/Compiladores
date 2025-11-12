package cf;

import java.util.*;

public class VirtualMachine {
    private final Stack<Object> stack = new Stack<>(); // pode conter Integer ou String
    private final Map<Integer, Object> memory = new HashMap<>();
    private final Map<String, Integer> labels = new HashMap<>();
    private final Map<String, String> stringTable = new HashMap<>();
    private final List<String> code;
    private int pc = 0;

    public VirtualMachine(List<String> code) {
        this.code = code;
        // Pré-processa labels e strings
        for (int i = 0; i < code.size(); i++) {
            String line = code.get(i).trim();
            if (line.startsWith("LABEL")) {
                String label = line.split(" ")[1];
                labels.put(label, i);
            } else if (line.contains(".str")) {
                String[] parts = line.split("\\.str");
                if (parts.length == 2) {
                    String name = parts[0].trim();
                    String value = parts[1].trim().replaceAll("^\\s*\"|\"\\s*$", ""); // remove aspas
                    stringTable.put(name, value);
                }
            }
        }
    }

    public void run() {
        while (pc < code.size()) {
            String line = code.get(pc).trim();
            pc++;

            if (line.isEmpty() || line.startsWith(";")) continue;
            String[] parts = line.split(" ");
            String instr = parts[0];

            switch (instr) {
                // --- Operações de pilha e memória ---
                case "PUSHI" -> stack.push(Integer.parseInt(parts[1]));

                case "PUSH_STR" -> {
                    String label = parts[1];
                    String strValue = stringTable.getOrDefault(label, "");
                    stack.push(strValue);
                }

                case "STORE" -> {
                    int addr = Integer.parseInt(parts[1]);
                    memory.put(addr, stack.pop());
                }

                case "LOAD" -> {
                    int addr = Integer.parseInt(parts[1]);
                    stack.push(memory.getOrDefault(addr, 0));
                }

                // --- Operações aritméticas ---
                case "ADD" -> {
                    Object b = stack.pop();
                    Object a = stack.pop();
                    if (a instanceof String || b instanceof String) {
                        stack.push(a.toString() + b.toString());
                    } else {
                        stack.push(((Integer) a) + ((Integer) b));
                    }
                }

                case "SUB" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a - b);
                }

                case "MOD" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a % b);
                }

                case "POW" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push((int) Math.pow(a, b));
                }

                // <-- INSIRA O NEG AQUI (depois de POW) -->
                case "NEG" -> {
                    Object a = stack.pop();
                    if (a instanceof Integer) {
                        stack.push(-((Integer) a));
                    } else {
                        System.err.println("⚠️ NEG só pode ser aplicado a números inteiros.");
                    }
                }

                // --- Operações relacionais e lógicas ---
                case "GT" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a > b ? 1 : 0);
                }

                case "LT" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a < b ? 1 : 0);
                }

                case "GE" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a >= b ? 1 : 0);
                }

                case "LE" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(a <= b ? 1 : 0);
                }

                case "EQ" -> {
                    Object b = stack.pop();
                    Object a = stack.pop();
                    if (a instanceof String || b instanceof String) {
                        stack.push(a.toString().equals(b.toString()) ? 1 : 0);
                    } else {
                        stack.push(((Integer) a).equals((Integer) b) ? 1 : 0);
                    }
                }

                case "NEQ" -> {
                    Object b = stack.pop();
                    Object a = stack.pop();
                    if (a instanceof String || b instanceof String) {
                        stack.push(!a.toString().equals(b.toString()) ? 1 : 0);
                    } else {
                        stack.push(!((Integer) a).equals((Integer) b) ? 1 : 0);
                    }
                }

                case "AND" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(((a != 0) && (b != 0)) ? 1 : 0);
                }

                case "OR" -> {
                    int b = (int) stack.pop();
                    int a = (int) stack.pop();
                    stack.push(((a != 0) || (b != 0)) ? 1 : 0);
                }

                // --- Controle de fluxo ---
                case "JZ" -> {
                    int val = (int) stack.pop();
                    if (val == 0) pc = labels.get(parts[1]);
                }

                case "JMP" -> pc = labels.get(parts[1]);

                // --- Saída ---
                case "PRINT_TOP" -> {
                    Object top = stack.peek();
                    String output = top.toString().replace("\\n", "\n");
                    System.out.println(output); // imprime e quebra linha
                }

                case "HALT" -> {
                    System.out.println("\n✅ Execução finalizada!");
                    return;
                }

                // --- Instruções ignoradas ou desconhecidas ---
                default -> {
                    if (instr.startsWith("LABEL")) {
                        // ignora labels
                    } else if (instr.startsWith("STR")) {
                        // ignora definições de string
                    } else {
                        System.err.println("⚠️ Instrução desconhecida: " + instr);
                    }
                }
            }
        }
    }
}

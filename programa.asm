.data
n: .word 0
soma: .word 0
i: .word 0
STR3: .asciiz "A soma de 1 ate "
STR4: .asciiz " e igual a "
STR5: .asciiz "\n"
NEWLINE: .asciiz "
"

.text
.globl main
main:
    li $t0, 50
    sw $t0, n
    li $t0, 0
    sw $t0, soma
    li $t0, 0
    sw $t0, i
    lw $t0, n
    sw $t0, i
    li $t0, 1
    move $t1, $t0
    li $t0, 1
    subu $t0, $zero, $t0
    move $t2, $t0
L0:
    lw $t3, i
    blez $t2, L0_neg
    bgt $t3, $t1, L1
    j L0_body
L0_neg:
    blt $t3, $t1, L1
L0_body:
    lw $t0, soma
    move $t4, $t0
    lw $t0, i
    addu $t0, $t4, $t0
    sw $t0, soma
    lw $t4, i
    addu $t4, $t4, $t2
    sw $t4, i
    j L0
L1:
    la $a0, STR3
    li $v0, 4
    syscall
    lw $t0, n
    move $a0, $t0
    li $v0, 1
    syscall
    la $a0, STR4
    li $v0, 4
    syscall
    lw $t0, soma
    move $a0, $t0
    li $v0, 1
    syscall
    la $a0, STR5
    li $v0, 4
    syscall
    la $a0, NEWLINE
    li $v0, 4
    syscall
    li $v0, 10
    syscall     # exit

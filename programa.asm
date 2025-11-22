.data
x: .word 0
d: .word 0
STR2: .asciiz " e primo!\n"
NEWLINE: .asciiz "
"
STR4: .asciiz " nao e primo!\n"

.text
.globl main
main:
    li $t0, 7
    sw $t0, x
    lw $t0, x
    move $t4, $t0
    li $t0, 1
    subu $t0, $t4, $t0
    sw $t0, d
L0:
    lw $t0, d
    move $t4, $t0
    li $t0, 1
    sgt $t0, $t4, $t0
    move $t4, $t0
    lw $t0, x
    move $t4, $t0
    lw $t0, d
    div $t4, $t0
    mfhi $t0
    move $t4, $t0
    li $t0, 0
    sne $t0, $t4, $t0
    and $t0, $t4, $t0
    beq $t0, $zero, L1
    lw $t0, d
    move $t4, $t0
    li $t0, 1
    subu $t0, $t4, $t0
    sw $t0, d
    j L0
L1:
    lw $t0, d
    move $t4, $t0
    li $t0, 1
    seq $t0, $t4, $t0
    beq $t0, $zero, L2
    lw $t0, x
    move $a0, $t0
    li $v0, 1
    syscall
    la $a0, STR2
    li $v0, 4
    syscall
    la $a0, NEWLINE
    li $v0, 4
    syscall
    j L3
L2:
    lw $t0, x
    move $a0, $t0
    li $v0, 1
    syscall
    la $a0, STR4
    li $v0, 4
    syscall
    la $a0, NEWLINE
    li $v0, 4
    syscall
L3:
    li $v0, 10
    syscall     # exit

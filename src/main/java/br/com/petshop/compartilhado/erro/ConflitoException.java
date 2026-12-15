package br.com.petshop.compartilhado.erro;

public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) { super(mensagem); }
}

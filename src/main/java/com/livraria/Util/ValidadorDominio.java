package com.livraria.Util;

import com.livraria.Exception.RegraNegocioException;
import java.util.regex.Pattern;

public class ValidadorDominio {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void validarTextoObrigatorio(String valor, String nomeCampo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' é obrigatório.");
        }
    }

    public static void validarEmail(String email) {
        validarTextoObrigatorio(email, "E-mail");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new RegraNegocioException("Validação Java: O e-mail informado é inválido.");
        }
    }

    public static String validarELimparCpf(String cpf) {
        validarTextoObrigatorio(cpf, "CPF");
        String limpo = cpf.replaceAll("\\D", "");

        if (limpo.length() != 11) {
            throw new RegraNegocioException("Validação Java: O CPF deve conter exatamente 11 dígitos.");
        }

        return limpo;
    }

    public static void validarValorPositivo(Double valor, String nomeCampo) {
        if (valor == null || valor <= 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' deve ser maior que zero.");
        }
    }

    public static void validarNaoNegativo(Integer valor, String nomeCampo) {
        if (valor == null || valor < 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' não pode ser negativo.");
        }
    }

    public static void validarQuantidadePositiva(Integer valor, String nomeCampo) {
        if (valor == null || valor <= 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' deve ser maior que zero.");
        }
    }
}
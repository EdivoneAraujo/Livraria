package com.livraria.Util;

import com.livraria.Exception.RegraNegocioException;
import java.time.LocalDate;
import java.util.regex.Pattern;

public class ValidadorDominio {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void validarTextoObrigatorio(String valor, String nomeCampo) {
        validarTextoObrigatorio(valor, nomeCampo, 150);
    }

    public static void validarTextoObrigatorio(String valor, String nomeCampo, int tamanhoMaximo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' é obrigatório.");
        }
        if (valor.trim().length() > tamanhoMaximo) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' ultrapassa o limite de " + tamanhoMaximo + " caracteres.");
        }
    }

    public static void validarNomeProprio(String nome, String nomeCampo) {
        validarTextoObrigatorio(nome, nomeCampo, 120);
        if (nome.matches(".*\\d.*")) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' não pode conter números.");
        }
    }

    public static String validarELimparTelefone(String telefone) {
        validarTextoObrigatorio(telefone, "Telefone", 20);
        // Aceita apenas dígitos, parênteses, hífen, espaço e '+' (bloqueia letras, #, @, %, etc.)
        if (!telefone.trim().matches("^[0-9()\\s+-]+$")) {
            throw new RegraNegocioException("Validação Java: O telefone deve conter apenas números e formatação válida.");
        }
        String limpo = telefone.replaceAll("\\D", "");
        if (limpo.length() < 10 || limpo.length() > 11) {
            throw new RegraNegocioException("Validação Java: O telefone deve conter 10 ou 11 dígitos numéricos.");
        }
        return limpo;
    }

    public static void validarEmail(String email) {
        validarTextoObrigatorio(email, "E-mail", 120);
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new RegraNegocioException("Validação Java: O e-mail informado é inválido.");
        }
    }

    public static String validarELimparCpf(String cpf) {
        validarTextoObrigatorio(cpf, "CPF", 14);
        // Aceita apenas dígitos, pontos e hífen (bloqueia letras, #, @, %, espaços, etc.)
        if (!cpf.trim().matches("^[0-9.-]+$")) {
            throw new RegraNegocioException("Validação Java: O CPF deve conter apenas números (ou formatação com pontos e hífen).");
        }
        String limpo = cpf.replaceAll("\\D", "");
        if (limpo.length() != 11) {
            throw new RegraNegocioException("Validação Java: O CPF deve conter exatamente 11 dígitos.");
        }
        return limpo;
    }

    public static void validarData(LocalDate data, String nomeCampo) {
        if (data == null) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' é obrigatório e deve ser uma data válida.");
        }
        int ano = data.getYear();
        if (ano < 1950 || ano > 2030) {
            throw new RegraNegocioException("Validação Java: O ano informado em '" + nomeCampo + "' deve estar entre 1950 e 2030.");
        }
    }

    public static void validarValorPositivo(Double valor, String nomeCampo) {
        if (valor == null || valor <= 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' deve ser maior que zero.");
        }
        if (valor > 100000.0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' excede o limite máximo permitido (R$ 100.000,00).");
        }
    }

    public static void validarNaoNegativo(Integer valor, String nomeCampo) {
        if (valor == null || valor < 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' não pode ser negativo.");
        }
        if (valor > 10000) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' excede o limite máximo permitido (10.000).");
        }
    }

    public static void validarQuantidadePositiva(Integer valor, String nomeCampo) {
        if (valor == null || valor <= 0) {
            throw new RegraNegocioException("Validação Java: O campo '" + nomeCampo + "' deve ser maior que zero.");
        }
        if (valor > 1000) {
            throw new RegraNegocioException("Validação Java: A quantidade em '" + nomeCampo + "' não pode ultrapassar 1.000 unidades por operação.");
        }
    }

    public static void validarNumeroEndereco(String numero) {
        validarTextoObrigatorio(numero, "Número", 20);
        // Aceita apenas números, letras, barra (para S/N), hífen e espaço (bloqueia #, @, %, etc.)
        if (!numero.trim().matches("^[a-zA-Z0-9\\s/-]+$")) {
            throw new RegraNegocioException("Validação Java: O número do endereço deve conter apenas números e letras (ex.: 120, 45A, S/N).");
        }
    }
}
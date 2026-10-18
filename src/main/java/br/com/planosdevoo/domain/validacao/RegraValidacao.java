package br.com.planosdevoo.domain.validacao;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Regra de validação de plano (Specification). Cada regra registra suas violações no resultado
 * sem interromper as demais; novas regras são novas implementações registradas no validador.
 */
public interface RegraValidacao {

    DateTimeFormatter FORMATO_HORARIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    void verificar(ContextoValidacao contexto, ResultadoValidacao resultado);

    static String formatar(LocalDateTime horario) {
        return horario.format(FORMATO_HORARIO);
    }
}

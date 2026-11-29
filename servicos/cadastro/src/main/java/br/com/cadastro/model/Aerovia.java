package br.com.cadastro.model;

/** Ligação aérea orientada. Imutável após o cadastro. */
public record Aerovia(String id, String origem, String destino, int distanciaKm) {

    public Aerovia {
        if (id == null || id.isBlank()) {
            throw new DadosInvalidosException("Identificador da aerovia é obrigatório");
        }
        if (origem == null || destino == null) {
            throw new DadosInvalidosException("Origem e destino da aerovia são obrigatórios");
        }
        if (origem.equals(destino)) {
            throw new DadosInvalidosException("Aerovia deve ligar aeroportos distintos");
        }
        if (distanciaKm <= 0) {
            throw new DadosInvalidosException("Distância da aerovia deve ser positiva");
        }
    }
}

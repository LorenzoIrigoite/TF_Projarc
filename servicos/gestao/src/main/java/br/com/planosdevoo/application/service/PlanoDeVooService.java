package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.PlanoReprovadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.port.out.AprovacaoPublisher;
import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.application.port.out.PlanoDeVooRepository;
import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.trajetoria.Trajetoria;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;
import br.com.planosdevoo.domain.validacao.ValidadorPlano;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Casos de uso do plano de voo. Operações que alteram um plano o carregam com bloqueio pessimista;
 * aprovação e cancelamento ocorrem em uma única transação (tudo ou nada).
 */
@Service
public class PlanoDeVooService {

    private final PlanoDeVooRepository planos;
    private final ReservaRepository reservas;
    private final AeroviaRepository aerovias;
    private final AeroportoRepository aeroportos;
    private final FrotaService frota;
    private final RedeAereaService rede;
    private final ValidadorPlano validador;
    private final AprovacaoPublisher publisher;
    private final Clock relogio;

    public PlanoDeVooService(PlanoDeVooRepository planos, ReservaRepository reservas, AeroviaRepository aerovias,
                             AeroportoRepository aeroportos, FrotaService frota, RedeAereaService rede,
                             ValidadorPlano validador, AprovacaoPublisher publisher, Clock relogio) {
        this.planos = planos;
        this.reservas = reservas;
        this.aerovias = aerovias;
        this.aeroportos = aeroportos;
        this.frota = frota;
        this.rede = rede;
        this.validador = validador;
        this.publisher = publisher;
        this.relogio = relogio;
    }

    // ---- Criação e edição (somente planos EM_EDICAO; nada é reservado)

    @Transactional
    public PlanoDetalhado criar(NovoPlano dados) {
        exigirReferencias(dados);
        PlanoDeVoo plano = PlanoDeVoo.novo(dados.pilotoId(), dados.prefixoAeronave(), dados.origem(), dados.destino(),
                dados.partida());
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado alterarDados(long id, NovoPlano dados) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.exigirEmEdicao();
        exigirReferencias(dados);
        plano.alterarDados(dados.pilotoId(), dados.prefixoAeronave(), dados.origem(), dados.destino(), dados.partida());
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado definirPercurso(long id, List<DadosTrecho> trechos) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.exigirEmEdicao();
        plano.definirPercurso(converter(trechos));
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado adicionarTrecho(long id, DadosTrecho trecho) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.exigirEmEdicao();
        plano.adicionarTrecho(converter(List.of(trecho)).getFirst());
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado substituirTrecho(long id, int ordem, DadosTrecho trecho) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.exigirEmEdicao();
        plano.substituirTrecho(ordem, converter(List.of(trecho)).getFirst());
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado removerTrecho(long id, int ordem) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.removerTrecho(ordem);
        return detalhar(planos.salvar(plano));
    }

    // ---- Consulta

    @Transactional(readOnly = true)
    public boolean existeAlgum() {
        return planos.existeAlgum();
    }

    @Transactional(readOnly = true)
    public PlanoDetalhado buscar(long id) {
        return detalhar(carregar(id));
    }

    /** Carrega frota e malha uma única vez para calcular as trajetórias de todos os planos listados. */
    @Transactional(readOnly = true)
    public List<PlanoDetalhado> listar(Optional<SituacaoPlano> situacao) {
        List<PlanoDeVoo> encontrados = planos.listar(situacao);
        if (encontrados.isEmpty()) {
            return List.of();
        }
        Map<String, Aeronave> frotaPorPrefixo = frota.listarAeronaves().stream()
                .collect(Collectors.toMap(Aeronave::prefixo, Function.identity()));
        Map<String, Aerovia> malha = aerovias.listar().stream()
                .collect(Collectors.toMap(Aerovia::id, Function.identity()));
        return encontrados.stream()
                .map(p -> new PlanoDetalhado(p, Trajetoria.calcular(p, frotaPorPrefixo.get(p.prefixoAeronave()), malha)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservasPlano reservas(long id) {
        carregar(id);
        return reservas.doPlano(id);
    }

    // ---- Validação, aprovação, cancelamento e abandono

    /** Verifica todas as regras com a disponibilidade atual; não altera o estado nem reserva recursos. */
    @Transactional(readOnly = true)
    public ResultadoValidacaoPlano validar(long id) {
        PlanoDeVoo plano = carregar(id);
        plano.exigirEmEdicao();
        PlanoDetalhado detalhe = detalhar(plano);
        return new ResultadoValidacaoPlano(detalhe, validar(detalhe));
    }

    /**
     * Revalida no momento da operação e efetiva todas as reservas na mesma transação. Se alguma
     * regra falhar ({@link PlanoReprovadoException}) ou um recurso for reservado concorrentemente
     * ({@link br.com.planosdevoo.application.ConflitoReservaException}), a transação é desfeita:
     * nenhuma reserva da tentativa permanece e o plano continua EM_EDICAO.
     */
    @Transactional
    public PlanoDetalhado aprovar(long id) {
        return aprovar(id, UUID.randomUUID().toString());
    }

    /**
     * Igual a {@link #aprovar(long)}, com {@code eventId} explícito (carga inicial:
     * {@link AprovacaoEfetivada#eventIdCargaInicial(long)}).
     */
    @Transactional
    public PlanoDetalhado aprovar(long id, String eventId) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.exigirEmEdicao();
        PlanoDetalhado detalhe = detalhar(plano);
        ResultadoValidacao resultado = validar(detalhe);
        if (!resultado.valido()) {
            throw new PlanoReprovadoException(id, resultado);
        }
        reservas.salvar(detalhe.trajetoria().reservasNecessarias(id));
        plano.aprovar();
        PlanoDeVoo salvo = planos.salvar(plano);
        PlanoDetalhado aprovado = new PlanoDetalhado(salvo, detalhe.trajetoria());
        publisher.publicar(AprovacaoEfetivada.de(
                eventId,
                LocalDateTime.now(relogio),
                aprovado.plano(),
                aprovado.trajetoria(),
                frota.buscarPiloto(aprovado.plano().pilotoId()),
                frota.buscarAeronave(aprovado.plano().prefixoAeronave())));
        return aprovado;
    }

    /** Cancela um plano aprovado cuja partida ainda não ocorreu e libera suas reservas. */
    @Transactional
    public PlanoDetalhado cancelar(long id) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.cancelar(LocalDateTime.now(relogio));
        reservas.removerDoPlano(id);
        return detalhar(planos.salvar(plano));
    }

    @Transactional
    public PlanoDetalhado abandonar(long id) {
        PlanoDeVoo plano = carregarParaAtualizacao(id);
        plano.abandonar();
        return detalhar(planos.salvar(plano));
    }

    // ---- Apoio

    private ResultadoValidacao validar(PlanoDetalhado detalhe) {
        PlanoDeVoo plano = detalhe.plano();
        Map<String, Aeroporto> mapaAeroportos = aeroportos.listar().stream()
                .collect(Collectors.toMap(Aeroporto::codigo, Function.identity()));
        Aeronave aeronave = frota.buscarAeronave(plano.prefixoAeronave());
        return validador.validar(new ContextoValidacao(plano, aeronave, aeroviasDo(plano), mapaAeroportos,
                detalhe.trajetoria(), reservas));
    }

    private PlanoDetalhado detalhar(PlanoDeVoo plano) {
        Aeronave aeronave = frota.buscarAeronave(plano.prefixoAeronave());
        return new PlanoDetalhado(plano, Trajetoria.calcular(plano, aeronave, aeroviasDo(plano)));
    }

    private Map<String, Aerovia> aeroviasDo(PlanoDeVoo plano) {
        return aerovias.buscarTodas(plano.trechos().stream().map(Trecho::aeroviaId).collect(Collectors.toSet()));
    }

    private List<Trecho> converter(List<DadosTrecho> dados) {
        Set<String> ids = dados.stream().map(DadosTrecho::aeroviaId).collect(Collectors.toSet());
        Map<String, Aerovia> existentes = aerovias.buscarTodas(ids);
        ids.stream().filter(idAerovia -> !existentes.containsKey(idAerovia)).findFirst().ifPresent(idAerovia -> {
            throw new RecursoNaoEncontradoException("Aerovia " + idAerovia + " não encontrada");
        });
        return dados.stream().map(DadosTrecho::paraTrecho).toList();
    }

    private void exigirReferencias(NovoPlano dados) {
        frota.buscarPiloto(dados.pilotoId());
        frota.buscarAeronave(dados.prefixoAeronave());
        rede.buscarAeroporto(dados.origem());
        rede.buscarAeroporto(dados.destino());
    }

    private PlanoDeVoo carregar(long id) {
        return planos.buscar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Plano " + id + " não encontrado"));
    }

    private PlanoDeVoo carregarParaAtualizacao(long id) {
        return planos.buscarParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Plano " + id + " não encontrado"));
    }
}

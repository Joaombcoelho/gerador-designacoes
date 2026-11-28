package br.com.geradordesignacoes.service;

import br.com.geradordesignacoes.dao.PessoaDAO;
import br.com.geradordesignacoes.model.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;

public class GeradorEscala {
    private final RegrasService regrasService;
    private final SeletorPessoaService seletorPessoaService;
    private final AvaliadorPessoaService avaliadorPessoaService;
    private final HistoricoDesignacoesService historicoService;
    private final PessoaService pessoaService;

    public GeradorEscala(RegrasService regrasService) {
        this.regrasService = regrasService;
        this.avaliadorPessoaService = new AvaliadorPessoaService();
        this.seletorPessoaService = new SeletorPessoaService(regrasService, avaliadorPessoaService);
        this.historicoService = new HistoricoDesignacoesService();
        this.pessoaService = new PessoaService(new PessoaDAO());
    }

    public ResultadoGeracaoEscala gerarEscala(LocalDate data, List<Parte> partes) {
        return gerarEscala(data, partes, pessoaService.listarAtivos());
    }

    public ResultadoGeracaoEscala gerarEscala(LocalDate data, List<Parte> partes, List<Pessoa> pessoas) {
        return gerar(data, partes, pessoas);
    }

    public ResultadoGeracaoEscala gerarEscalaSemPersistir(
            LocalDate data,
            List<Parte> partes,
            List<Pessoa> pessoas,
            HistoricoDesignacoes historico
    ) {
        return gerarSemPersistir(
                data,
                partes,
                pessoas,
                historico
        );
    }

    public ResultadoGeracaoEscala gerar(LocalDate data, List<Parte> partes, List<Pessoa> pessoas) {
        return gerar(data, partes, pessoas, historicoService.getHistorico());
    }

    public ResultadoGeracaoEscala gerar(LocalDate data, List<Parte> partes, List<Pessoa> pessoas, List<ParticipacaoDesignacao> historico) {
        return gerar(data, partes, pessoas, new HistoricoDesignacoes(historico));
    }

    public ResultadoGeracaoEscala gerar(LocalDate data, List<Parte> partes, List<Pessoa> pessoas, HistoricoDesignacoes historico) {
        return gerarInterno(data, partes, pessoas, historico, true);
    }

    /**
     * Gera a escala sem persistir as novas participações. * Útil quando outra camada precisa coordenar várias salas.
     */
    public ResultadoGeracaoEscala gerarSemPersistir(LocalDate data, List<Parte> partes, List<Pessoa> pessoas, HistoricoDesignacoes historico) {
        return gerarInterno(data, partes, pessoas, historico, false);
    }

    /**
     * Retorna uma cópia do histórico atual.
     */
    public HistoricoDesignacoes obterHistorico() {
        return new HistoricoDesignacoes(
                historicoService.getHistorico().participacoes()
        );
    }

    /**
     * Gera sem persistir, utilizando as pessoas cadastradas.
     */
    public ResultadoGeracaoEscala gerarSemPersistir(
            LocalDate data,
            List<Parte> partes,
            HistoricoDesignacoes historico
    ) {
        return gerarSemPersistir(
                data,
                partes,
                pessoaService.listarAtivos(),
                historico
        );
    }

    /**
     * Persiste o histórico de uma data após a confirmação.
     */
    public void salvarHistoricoGeracao(
            LocalDate data,
            List<ParticipacaoDesignacao> participacoes
    ) {
        historicoService.salvarGeracao(
                data,
                participacoes
        );
    }

    /**
     * Atualiza o histórico em memória após uma persistência coordenada
     * por outra camada e já confirmada no banco.
     */
    public void recarregarHistorico() {
        historicoService.carregar();
    }

    private ResultadoGeracaoEscala gerarInterno(LocalDate data, List<Parte> partes, List<Pessoa> pessoas, HistoricoDesignacoes historico, boolean persistir) {
        List<Designacao> designacoes = new ArrayList<>();
        List<String> erros = new ArrayList<>();
        List<DiagnosticoSelecaoPessoa> diagnosticos = new ArrayList<>();
        List<Parte> partesOrdenadas = ordenarPartesComPresidentePrimeiro(partes);
        ControleDesignacoes controleDesignacoes = criarControleDesignacoes(historico);
        Pessoa presidenteDaReuniao = processarPartes(data, partesOrdenadas, pessoas, designacoes, controleDesignacoes, diagnosticos, erros);
        if (persistir) {
            salvarNovasParticipacoes(controleDesignacoes, historico);
        }
        Escala escala = criarEscala(data, designacoes, presidenteDaReuniao);
        return new ResultadoGeracaoEscala(escala, controleDesignacoes.getParticipacoes(), erros, diagnosticos);
    }

    private ControleDesignacoes criarControleDesignacoes(HistoricoDesignacoes historico) {
        HistoricoDesignacoes historicoControle = new HistoricoDesignacoes(historico.participacoes());
        return new ControleDesignacoes(historicoControle);
    }

    private Pessoa processarPartes(LocalDate data, List<Parte> partesOrdenadas, List<Pessoa> pessoas, List<Designacao> designacoes, ControleDesignacoes controleDesignacoes, List<DiagnosticoSelecaoPessoa> diagnosticos, List<String> erros) {
        Pessoa presidenteDaReuniao = null;
        for (Parte parte : partesOrdenadas) {
            boolean gerou = processarParte(data, parte, pessoas, designacoes, controleDesignacoes, diagnosticos, erros, presidenteDaReuniao);
            if (gerou && parte.getTipo() == TipoParte.PRESIDENTE_REUNIAO) {
                presidenteDaReuniao = designacoes.get(designacoes.size() - 1).responsavel();
                controleDesignacoes.definirPresidente(presidenteDaReuniao);
            }
            if (!gerou && parte.getTipo() != TipoParte.DIRIGENTE_ESTUDO) {
                erros.add("Não foi possível gerar a parte: " + parte.getNome());
            }
        }
        return presidenteDaReuniao;
    }

    private boolean processarParte(LocalDate data, Parte parte, List<Pessoa> pessoas, List<Designacao> designacoes, ControleDesignacoes controleDesignacoes, List<DiagnosticoSelecaoPessoa> diagnosticos, List<String> erros, Pessoa presidenteDaReuniao) {
        if (parte.getTipo() == TipoParte.DEMONSTRACAO) {
            return designarDemonstracao(data, parte, pessoas, designacoes, controleDesignacoes);
        }
        if (parte.getTipo() == TipoParte.DIRIGENTE_ESTUDO) {
            return designarDirigenteEstudo(data, parte, pessoas, designacoes, controleDesignacoes, diagnosticos, erros);
        }
        return designarParteIndividual(data, parte, pessoas, designacoes, controleDesignacoes, diagnosticos, presidenteDaReuniao);
    }

    private boolean designarParteIndividual(LocalDate data, Parte parte, List<Pessoa> pessoas, List<Designacao> designacoes, ControleDesignacoes controleDesignacoes, List<DiagnosticoSelecaoPessoa> diagnosticos, Pessoa presidenteDaReuniao) {
        Pessoa participante;
        if (parte.necessitaParticipacao(TipoParticipacao.ORACAO_FINAL)) {
            if (presidenteDaReuniao == null) {
                return false;
            }
            participante = presidenteDaReuniao;
        } else {
            DiagnosticoSelecaoPessoa diagnostico = seletorPessoaService.selecionarComDiagnostico(parte, pessoas, controleDesignacoes, data);
            diagnosticos.add(diagnostico);
            if (diagnostico.escolhido() == null) {
                return false;
            }
            participante = diagnostico.escolhido().getPessoa();
        }
        TipoParticipacao tipoParticipacao = determinarParticipacaoIndividual(parte);
        designacoes.add(new Designacao(data, parte, participante, null));
        controleDesignacoes.registrarParticipacao(new ParticipacaoDesignacao(data, participante, parte, tipoParticipacao));
        return true;
    }

    private boolean designarDemonstracao(LocalDate data, Parte parte, List<Pessoa> pessoas, List<Designacao> designacoes, ControleDesignacoes controleDesignacoes) {
        MelhorDuplaDemonstracao dupla = selecionarMelhorDuplaDemonstracao(data, parte, pessoas, controleDesignacoes);
        if (dupla == null) {
            return false;
        }
        designacoes.add(new Designacao(data, parte, dupla.responsavel(), dupla.ajudante()));
        controleDesignacoes.registrarParticipacao(new ParticipacaoDesignacao(data, dupla.responsavel(), parte, encontrarParticipacao(parte, TipoParticipacao.RESPONSAVEL)));
        controleDesignacoes.registrarParticipacao(new ParticipacaoDesignacao(data, dupla.ajudante(), parte, encontrarParticipacao(parte, TipoParticipacao.AJUDANTE)));
        return true;
    }

    private boolean designarDirigenteEstudo(LocalDate data, Parte parte, List<Pessoa> pessoas, List<Designacao> designacoes, ControleDesignacoes controleDesignacoes, List<DiagnosticoSelecaoPessoa> diagnosticos, List<String> erros) {
        DiagnosticoSelecaoPessoa diagnosticoDirigente =
                seletorPessoaService.selecionarComDiagnostico(
                        parte,
                        pessoas,
                        controleDesignacoes,
                        data,
                        TipoParticipacao.DIRIGENTE
                );
        diagnosticos.add(diagnosticoDirigente);

        Pessoa dirigente = diagnosticoDirigente.escolhido() == null
                ? null
                : diagnosticoDirigente.escolhido().getPessoa();

        if (dirigente != null) {
            designacoes.add(new Designacao(data, parte, dirigente, null));
            controleDesignacoes.registrarParticipacao(
                    new ParticipacaoDesignacao(
                            data,
                            dirigente,
                            parte,
                            TipoParticipacao.DIRIGENTE
                    )
            );
        } else {
            erros.add("Não foi possível designar o Dirigente do Estudo Bíblico.");
        }

        List<Pessoa> pessoasSemDirigente = pessoas.stream()
                .filter(pessoa -> dirigente == null || !pessoa.equals(dirigente))
                .toList();
        DiagnosticoSelecaoPessoa diagnosticoLeitor =
                seletorPessoaService.selecionarComDiagnostico(
                        parte,
                        pessoasSemDirigente,
                        controleDesignacoes,
                        data,
                        TipoParticipacao.AJUDANTE
                );
        diagnosticos.add(diagnosticoLeitor);

        Pessoa leitor = diagnosticoLeitor.escolhido() == null
                ? null
                : diagnosticoLeitor.escolhido().getPessoa();

        if (leitor != null) {
            designacoes.add(new Designacao(data, parte, null, leitor));
            controleDesignacoes.registrarParticipacao(
                    new ParticipacaoDesignacao(
                            data,
                            leitor,
                            parte,
                            TipoParticipacao.AJUDANTE
                    )
            );
        } else {
            erros.add("Não foi possível designar o Leitor do Estudo Bíblico.");
        }

        return dirigente != null || leitor != null;
    }

    private MelhorDuplaDemonstracao selecionarMelhorDuplaDemonstracao(LocalDate data, Parte parte, List<Pessoa> pessoas, ControleDesignacoes controleDesignacoes) {
        List<Pessoa> pessoasJaDesignadas = controleDesignacoes.getPessoasDesignadas();
        YearMonth mes = YearMonth.from(data);
        List<Pessoa> pessoasOrdenadas = new ArrayList<>(pessoas);
        pessoasOrdenadas.sort(Comparator.comparingInt(p ->
                java.util.Objects.hash(p.getId(), p.getNome(), mes.getYear(), mes.getMonthValue())));
        MelhorDuplaDemonstracao melhor = null;
        int melhorPontuacao = Integer.MIN_VALUE;
        long menorUsoMensalDaDupla = Long.MAX_VALUE;
        for (Pessoa responsavel : pessoasOrdenadas) {
            for (Pessoa ajudante : pessoasOrdenadas) {
                if (responsavel.equals(ajudante)) {
                    continue;
                }

                /*
                 * Regra do Presidente:
                 *
                 * O Presidente pode acumular somente
                 * com a Oração Final.
                 *
                 * A demonstração possui duas participações
                 * (responsável e ajudante), portanto o
                 * Presidente não pode participar dela.
                 */
                if (controleDesignacoes.ehPresidente(responsavel)
                        || controleDesignacoes.ehPresidente(ajudante)) {
                    continue;
                }

                if (!regrasService.podeFormarDemonstracao(parte, responsavel, ajudante, pessoasJaDesignadas)) {
                    continue;
                }
                ResultadoAvaliacaoPessoa avaliacaoResponsavel =
                        avaliadorPessoaService.avaliar(
                                responsavel, parte, controleDesignacoes,
                                TipoParticipacao.RESPONSAVEL);
                ResultadoAvaliacaoPessoa avaliacaoAjudante =
                        avaliadorPessoaService.avaliar(
                                ajudante, parte, controleDesignacoes,
                                TipoParticipacao.AJUDANTE);
                long participacoesResponsavel = controleDesignacoes
                        .quantidadeParticipacoesDemonstracaoNoMes(responsavel, mes);
                long participacoesAjudante = controleDesignacoes
                        .quantidadeParticipacoesDemonstracaoNoMes(ajudante, mes);
                long repeticoesDupla = controleDesignacoes.quantidadeVezesDuplaNoMes(
                        responsavel, ajudante, mes);
                // Primeiro esgota a primeira rodada global: a soma de usos
                // mensais dos dois participantes tem prioridade absoluta.
                // A avaliação e a repetição da dupla só desempata candidatos
                // com o mesmo nível de uso mensal.
                long usoMensalDaDupla = participacoesResponsavel + participacoesAjudante;
                int pontuacao = avaliacaoResponsavel.getTotal()
                        + avaliacaoAjudante.getTotal()
                        - (int) repeticoesDupla * 1_000;
                MelhorDuplaDemonstracao candidata =
                        new MelhorDuplaDemonstracao(responsavel, ajudante, pontuacao);
                if (melhor == null
                        || usoMensalDaDupla < menorUsoMensalDaDupla
                        || (usoMensalDaDupla == menorUsoMensalDaDupla
                        && pontuacao > melhorPontuacao)) {
                    melhor = candidata;
                    menorUsoMensalDaDupla = usoMensalDaDupla;
                    melhorPontuacao = pontuacao;
                }
            }
        }
        return melhor;
    }

    private TipoParticipacao encontrarParticipacao(Parte parte, TipoParticipacao esperada) {
        return parte.getParticipacoesNecessarias().stream().filter(tipo -> tipo == esperada).findFirst().orElseThrow(() -> new IllegalStateException("A parte " + parte.getNome() + " não possui a participação " + esperada));
    }

    private TipoParticipacao determinarParticipacaoIndividual(Parte parte) {
        return parte.getParticipacoesNecessarias().stream().findFirst().orElseThrow(() -> new IllegalStateException("Parte sem participação definida: " + parte.getNome()));
    }

    private record MelhorDuplaDemonstracao(Pessoa responsavel, Pessoa ajudante, int pontuacaoTotal) {
    }

    private void salvarHistorico(List<ParticipacaoDesignacao> participacoes) {
        historicoService.salvarGeracao(participacoes);
    }

    private void salvarNovasParticipacoes(ControleDesignacoes controleDesignacoes, HistoricoDesignacoes historico) {
        int quantidadeHistorica = historico.participacoes().size();
        List<ParticipacaoDesignacao> todasParticipacoes = controleDesignacoes.getParticipacoes();
        List<ParticipacaoDesignacao> novasParticipacoes = todasParticipacoes.subList(quantidadeHistorica, todasParticipacoes.size());
        salvarHistorico(novasParticipacoes);
    }

    private Escala criarEscala(LocalDate data, List<Designacao> designacoes, Pessoa presidenteDaReuniao) {
        Escala escala = new Escala(data, designacoes);
        escala.setPresidente(presidenteDaReuniao);

        for (Designacao designacao : designacoes) {
            TipoParte tipo = designacao.parte().getTipo();
            Pessoa participante = designacao.responsavel() != null
                    ? designacao.responsavel()
                    : designacao.ajudante();

            if (participante == null) {
                continue;
            }

            if (tipo == TipoParte.DIRIGENTE_ESTUDO) {
                escala.setDirigente(participante);
            } else if (tipo == TipoParte.ORACAO_INICIAL) {
                escala.setOracaoInicial(participante);
            }
        }

        return escala;
    }

    private List<Parte> ordenarPartesComPresidentePrimeiro(List<Parte> partes) {
        List<Parte> partesOrdenadas = new ArrayList<>();
        partes.stream().filter(parte -> parte.getTipo() == TipoParte.PRESIDENTE_REUNIAO).findFirst().ifPresent(partesOrdenadas::add);
        partes.stream().filter(parte -> parte.getTipo() != TipoParte.PRESIDENTE_REUNIAO).forEach(partesOrdenadas::add);
        return partesOrdenadas;
    }
}
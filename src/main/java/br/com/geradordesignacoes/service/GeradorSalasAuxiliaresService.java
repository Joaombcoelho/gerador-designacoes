
package br.com.geradordesignacoes.service;

import br.com.geradordesignacoes.model.*;
import java.util.EnumMap;
import java.util.Map;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Gera designações exclusivamente para as salas auxiliares.
 * Não altera nem regenera as designações da Sala Principal.
 */
public class GeradorSalasAuxiliaresService {

    private final RegrasSalasAuxiliaresService regrasService;

    public GeradorSalasAuxiliaresService() {
        this(new RegrasSalasAuxiliaresService());
    }

    public GeradorSalasAuxiliaresService(
            RegrasSalasAuxiliaresService regrasService
    ) {
        this.regrasService = Objects.requireNonNull(regrasService);
    }

    /**
     * Retorna as partes elegíveis para uma sala auxiliar.
     */
    public List<Parte> filtrarPartesElegiveis(
            List<Parte> partes
    ) {
        if (partes == null || partes.isEmpty()) {
            return List.of();
        }

        return partes.stream()
                .filter(regrasService::parteElegivel)
                .toList();
    }

    /**
     * Retorna as pessoas aptas a exercer uma participação
     * específica em determinada sala.
     */
    public List<Pessoa> filtrarCandidatos(
            List<Pessoa> pessoas,
            Parte parte,
            SalaAuxiliar sala,
            TipoParticipacao participacao
    ) {
        if (pessoas == null
                || parte == null
                || sala == null
                || participacao == null) {
            return List.of();
        }

        return pessoas.stream()
                .filter(Objects::nonNull)
                .filter(pessoa ->
                        regrasService.podeExercerParticipacaoNaSala(
                                pessoa,
                                parte,
                                sala,
                                participacao
                        )
                )
                .toList();
    }

    /**
     * Converte a sala auxiliar para o modelo de designação.
     */
    public SalaDesignacao converterSala(
            SalaAuxiliar sala
    ) {
        Objects.requireNonNull(sala, "A sala não pode ser nula.");

        return switch (sala) {
            case B -> SalaDesignacao.B;
            case C -> SalaDesignacao.C;
        };
    }


    public ResultadoGeracaoSalasAuxiliares gerar(
            LocalDate data,
            List<Parte> partes,
            List<Pessoa> pessoas,
            List<Designacao> designacoesPrincipais,
            boolean salaBHabilitada,
            boolean salaCHabilitada
    ) {
        return gerar(data, partes, pessoas, designacoesPrincipais,
                salaBHabilitada, salaCHabilitada, new HistoricoDesignacoes());
    }

    public ResultadoGeracaoSalasAuxiliares gerar(
            LocalDate data,
            List<Parte> partes,
            List<Pessoa> pessoas,
            List<Designacao> designacoesPrincipais,
            boolean salaBHabilitada,
            boolean salaCHabilitada,
            HistoricoDesignacoes historicoMensal
    ) {
        Objects.requireNonNull(data, "A data não pode ser nula.");
        Objects.requireNonNull(partes, "As partes não podem ser nulas.");
        Objects.requireNonNull(pessoas, "As pessoas não podem ser nulas.");
        Objects.requireNonNull(
                designacoesPrincipais,
                "As designações principais não podem ser nulas."
        );

        List<Designacao> geradas = new ArrayList<>();
        List<String> erros = new ArrayList<>();
        ControleDesignacoes controleRodizio = new ControleDesignacoes(
                historicoMensal == null ? new HistoricoDesignacoes() : historicoMensal);
        registrarDesignacoesPrincipais(controleRodizio, designacoesPrincipais);

        if (!salaBHabilitada && !salaCHabilitada) {
            return new ResultadoGeracaoSalasAuxiliares(geradas, erros);
        }
        Map<TipoParticipacao, Integer> cursores =
                new EnumMap<>(TipoParticipacao.class);

        for (TipoParticipacao tipo : TipoParticipacao.values()) {
            cursores.put(tipo, 0);
        }

        List<Parte> partesElegiveis = filtrarPartesElegiveis(partes);

        for (Parte parte : partesElegiveis) {
            if (salaBHabilitada) {
                gerarParaSala(
                        data, parte, pessoas, designacoesPrincipais,
                        geradas, SalaAuxiliar.B, cursores, controleRodizio, erros
                );
            }

            if (salaCHabilitada) {
                gerarParaSala(
                        data, parte, pessoas, designacoesPrincipais,
                        geradas, SalaAuxiliar.C, cursores, controleRodizio, erros
                );
            }
        }

        return new ResultadoGeracaoSalasAuxiliares(geradas, erros);
    }

    private void gerarParaSala(
            LocalDate data,
            Parte parte,
            List<Pessoa> pessoas,
            List<Designacao> designacoesPrincipais,
            List<Designacao> geradas,
            SalaAuxiliar sala,
            Map<TipoParticipacao, Integer> cursores,
            ControleDesignacoes controleRodizio,
            List<String> erros
    ) {
        List<Pessoa> bloqueadas = new ArrayList<>();

        adicionarParticipantesDaParte(
                bloqueadas, designacoesPrincipais, parte
        );
        adicionarParticipantesDaParte(
                bloqueadas, geradas, parte
        );

        SalaDesignacao salaDesignacao = converterSala(sala);

        if (parte.getTipo() == TipoParte.LEITURA) {
            Pessoa leitor = selecionarCandidato(
                    pessoas, bloqueadas, parte, sala,
                    TipoParticipacao.LEITOR, cursores, data, controleRodizio
            );

            if (leitor == null) {
                erros.add(
                        "Não foi possível designar um leitor para a parte '"
                                + parte.getNome() + "' na Sala " + sala + "."
                );
                return;
            }

            geradas.add(
                    new Designacao(data, parte, leitor, null, salaDesignacao)
            );
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, leitor, parte, TipoParticipacao.LEITOR, salaDesignacao));
            return;
        }

        if (parte.getTipo() == TipoParte.DISCURSO) {
            Pessoa orador = selecionarCandidato(
                    pessoas,
                    bloqueadas,
                    parte,
                    sala,
                    TipoParticipacao.ORADOR,
                    cursores, data, controleRodizio
            );

            if (orador == null) {
                erros.add(
                        "Não foi possível designar um orador para a parte '"
                                + parte.getNome()
                                + "' na Sala " + sala + "."
                );
                return;
            }

            geradas.add(
                    new Designacao(
                            data,
                            parte,
                            orador,
                            null,
                            salaDesignacao
                    )
            );
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, orador, parte, TipoParticipacao.ORADOR, salaDesignacao));
            return;
        }

        if (parte.getTipo() == TipoParte.DEMONSTRACAO) {
            DuplaDemonstracao dupla = selecionarDuplaDemonstracao(
                    pessoas, bloqueadas, parte, sala, cursores, data, controleRodizio
            );

            if (dupla == null) {
                List<Pessoa> responsaveisDisponiveis = filtrarCandidatos(
                        pessoas, parte, sala, TipoParticipacao.RESPONSAVEL
                ).stream().filter(p -> !bloqueadas.contains(p)).toList();
                List<Pessoa> ajudantesDisponiveis = filtrarCandidatos(
                        pessoas, parte, sala, TipoParticipacao.AJUDANTE
                ).stream().filter(p -> !bloqueadas.contains(p)).toList();

                boolean existeAjudanteDiferente = responsaveisDisponiveis.stream()
                        .anyMatch(responsavel -> ajudantesDisponiveis.stream()
                                .anyMatch(ajudante -> !responsavel.equals(ajudante)));

                String mensagemErro;
                if (responsaveisDisponiveis.isEmpty()) {
                    mensagemErro = "Não foi possível designar um responsável";
                } else if (!existeAjudanteDiferente) {
                    mensagemErro = "Não foi possível designar um ajudante";
                } else {
                    mensagemErro = "Não foi possível formar uma dupla";
                }

                erros.add(
                        mensagemErro + " para a parte '" + parte.getNome()
                                + "' na Sala " + sala + "."
                );
                return;
            }

            geradas.add(
                    new Designacao(
                            data, parte, dupla.responsavel(), dupla.ajudante(), salaDesignacao
                    )
            );
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, dupla.responsavel(), parte, TipoParticipacao.RESPONSAVEL, salaDesignacao));
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, dupla.ajudante(), parte, TipoParticipacao.AJUDANTE, salaDesignacao));
        }
    }

    /**
     * Seleciona responsável e ajudante em conjunto. A escolha conjunta é
     * necessária para evitar repetir uma dupla que já atuou no mês em
     * qualquer sala, sempre que existir outra combinação elegível.
     */
    private DuplaDemonstracao selecionarDuplaDemonstracao(
            List<Pessoa> pessoas,
            List<Pessoa> bloqueadas,
            Parte parte,
            SalaAuxiliar sala,
            Map<TipoParticipacao, Integer> cursores,
            LocalDate data,
            ControleDesignacoes controle
    ) {
        List<Pessoa> responsaveis = filtrarCandidatos(
                pessoas, parte, sala, TipoParticipacao.RESPONSAVEL);
        List<Pessoa> ajudantes = filtrarCandidatos(
                pessoas, parte, sala, TipoParticipacao.AJUDANTE);
        java.time.YearMonth mes = java.time.YearMonth.from(data);

        DuplaDemonstracao melhorSemRepeticao = null;
        DuplaDemonstracao melhorComRepeticao = null;
        long menorUsoSemRepeticao = Long.MAX_VALUE;
        long menorUsoComRepeticao = Long.MAX_VALUE;
        int inicioResponsavel = Math.floorMod(
                cursores.getOrDefault(TipoParticipacao.RESPONSAVEL, 0),
                Math.max(1, pessoas.size()));
        int inicioAjudante = Math.floorMod(
                cursores.getOrDefault(TipoParticipacao.AJUDANTE, 0),
                Math.max(1, pessoas.size()));

        for (int deslocamentoResponsavel = 0;
             deslocamentoResponsavel < pessoas.size();
             deslocamentoResponsavel++) {
            Pessoa responsavel = pessoas.get(
                    (inicioResponsavel + deslocamentoResponsavel) % pessoas.size());
            if (responsavel == null || bloqueadas.contains(responsavel)
                    || !responsaveis.contains(responsavel)) {
                continue;
            }

            for (int deslocamentoAjudante = 0;
                 deslocamentoAjudante < pessoas.size();
                 deslocamentoAjudante++) {
                Pessoa ajudante = pessoas.get(
                        (inicioAjudante + deslocamentoAjudante) % pessoas.size());
                if (ajudante == null || responsavel.equals(ajudante)
                        || bloqueadas.contains(ajudante)
                        || !ajudantes.contains(ajudante)) {
                    continue;
                }

                long usoMensal = controle.quantidadeParticipacoesDemonstracaoNoMes(
                        responsavel, mes)
                        + controle.quantidadeParticipacoesDemonstracaoNoMes(ajudante, mes);
                boolean repetida = controle.quantidadeVezesDuplaNoMes(
                        responsavel, ajudante, mes) > 0;
                DuplaDemonstracao candidata =
                        new DuplaDemonstracao(responsavel, ajudante);

                if (!repetida && usoMensal < menorUsoSemRepeticao) {
                    melhorSemRepeticao = candidata;
                    menorUsoSemRepeticao = usoMensal;
                } else if (repetida && usoMensal < menorUsoComRepeticao) {
                    melhorComRepeticao = candidata;
                    menorUsoComRepeticao = usoMensal;
                }
            }
        }

        DuplaDemonstracao escolhida = melhorSemRepeticao != null
                ? melhorSemRepeticao
                : melhorComRepeticao;
        if (escolhida == null) {
            return null;
        }

        cursores.put(TipoParticipacao.RESPONSAVEL,
                (pessoas.indexOf(escolhida.responsavel()) + 1) % pessoas.size());
        cursores.put(TipoParticipacao.AJUDANTE,
                (pessoas.indexOf(escolhida.ajudante()) + 1) % pessoas.size());
        return escolhida;
    }

    private record DuplaDemonstracao(Pessoa responsavel, Pessoa ajudante) {
    }

    private Pessoa selecionarCandidato(
            List<Pessoa> pessoas,
            List<Pessoa> bloqueadas,
            Parte parte,
            SalaAuxiliar sala,
            TipoParticipacao participacao,
            Map<TipoParticipacao, Integer> cursores,
            LocalDate data,
            ControleDesignacoes controleRodizio
    ) {
        if (pessoas.isEmpty()) {
            return null;
        }

        List<Pessoa> candidatos = filtrarCandidatos(
                pessoas,
                parte,
                sala,
                participacao
        );

        int inicio = Math.floorMod(
                cursores.getOrDefault(participacao, 0),
                pessoas.size()
        );
        long menorUsoMensal = candidatos.stream()
                .filter(p -> !bloqueadas.contains(p))
                .mapToLong(p -> quantidadeNoMesSePapelDeDemonstracao(
                        controleRodizio, p, participacao, data))
                .min().orElse(0);

        for (int deslocamento = 0;
             deslocamento < pessoas.size();
             deslocamento++) {

            int indice = (inicio + deslocamento) % pessoas.size();
            Pessoa candidato = pessoas.get(indice);

            if (candidato == null
                    || !candidatos.contains(candidato)
                    || bloqueadas.contains(candidato)
                    || quantidadeNoMesSePapelDeDemonstracao(
                            controleRodizio, candidato, participacao, data) > menorUsoMensal) {
                continue;
            }

            // A próxima busca desta função começa após
            // a posição do candidato efetivamente selecionado.
            cursores.put(
                    participacao,
                    (indice + 1) % pessoas.size()
            );

            return candidato;
        }

        return null;
    }

    private long quantidadeNoMesSePapelDeDemonstracao(
            ControleDesignacoes controle,
            Pessoa pessoa,
            TipoParticipacao participacao,
            LocalDate data
    ) {
        if (participacao != TipoParticipacao.RESPONSAVEL
                && participacao != TipoParticipacao.AJUDANTE) {
            return 0;
        }
        // Responsável e ajudante compartilham a mesma rodada mensal,
        // considerando também as participações das outras salas.
        return controle.quantidadeParticipacoesDemonstracaoNoMes(
                pessoa, java.time.YearMonth.from(data));
    }

    private void registrarDesignacoesPrincipais(
            ControleDesignacoes controle,
            List<Designacao> designacoes
    ) {
        for (Designacao designacao : designacoes) {
            TipoParte tipo = designacao.parte().getTipo();
            if (tipo == TipoParte.DEMONSTRACAO) {
                if (designacao.responsavel() != null) {
                    controle.registrarParticipacao(new ParticipacaoDesignacao(
                            designacao.data(), designacao.responsavel(), designacao.parte(),
                            TipoParticipacao.RESPONSAVEL, designacao.sala()));
                }
                if (designacao.ajudante() != null) {
                    controle.registrarParticipacao(new ParticipacaoDesignacao(
                            designacao.data(), designacao.ajudante(), designacao.parte(),
                            TipoParticipacao.AJUDANTE, designacao.sala()));
                }
            }
        }
    }

    private void adicionarParticipantesDaParte(
            List<Pessoa> destino,
            List<Designacao> designacoes,
            Parte parte
    ) {
        for (Designacao designacao : designacoes) {
            if (!mesmaParte(designacao.parte(), parte)) {
                continue;
            }

            if (designacao.responsavel() != null
                    && !destino.contains(designacao.responsavel())) {
                destino.add(designacao.responsavel());
            }

            if (designacao.ajudante() != null
                    && !destino.contains(designacao.ajudante())) {
                destino.add(designacao.ajudante());
            }
        }
    }

    private boolean mesmaParte(Parte primeira, Parte segunda) {
        if (primeira == segunda || primeira.equals(segunda)) {
            return true;
        }

        if (primeira.getId() != null && segunda.getId() != null) {
            return primeira.getId().equals(segunda.getId());
        }

        return primeira.getTipo() == segunda.getTipo()
                && primeira.getNome().equals(segunda.getNome());
    }
}

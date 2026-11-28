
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
            Pessoa responsavel = selecionarCandidato(
                    pessoas, bloqueadas, parte, sala,
                    TipoParticipacao.RESPONSAVEL, cursores, data, controleRodizio
            );

            if (responsavel == null) {
                erros.add(
                        "Não foi possível designar um responsável para a parte '"
                                + parte.getNome() + "' na Sala " + sala + "."
                );
                return;
            }

            bloqueadas.add(responsavel);

            Pessoa ajudante = selecionarCandidato(
                    pessoas, bloqueadas, parte, sala,
                    TipoParticipacao.AJUDANTE, cursores, data, controleRodizio
            );

            if (ajudante == null) {
                erros.add(
                        "Não foi possível designar um ajudante para a parte '"
                                + parte.getNome() + "' na Sala " + sala + "."
                );
                return;
            }

            geradas.add(
                    new Designacao(
                            data, parte, responsavel, ajudante, salaDesignacao
                    )
            );
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, responsavel, parte, TipoParticipacao.RESPONSAVEL, salaDesignacao));
            controleRodizio.registrarParticipacao(new ParticipacaoDesignacao(
                    data, ajudante, parte, TipoParticipacao.AJUDANTE, salaDesignacao));
        }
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

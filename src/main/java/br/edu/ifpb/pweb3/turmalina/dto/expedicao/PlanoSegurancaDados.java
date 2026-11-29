package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PlanoSegurancaDados(
        @NotBlank String procedimentosEvacuacao,
        @NotBlank @Size(max = 200) String pontoEncontroExterno,
        @NotNull @Positive Integer tempoMaximoSemComunicacaoMin,
        @NotBlank @Size(max = 20) String telefoneEmergencia,
        @NotNull Boolean necessitaEquipeMedica) {
}

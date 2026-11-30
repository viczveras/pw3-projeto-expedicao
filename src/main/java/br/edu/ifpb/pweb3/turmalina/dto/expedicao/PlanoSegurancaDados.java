package br.edu.ifpb.pweb3.turmalina.dto.expedicao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Plano de segurança da expedição.")
public record PlanoSegurancaDados(
        @Schema(description = "Como a equipe deixa a caverna em emergência.",
                example = "Retornar pela linha-guia até a entrada.")
        @NotBlank String procedimentosEvacuacao,
        @Schema(description = "Local de encontro fora da caverna.", example = "Portaria do parque")
        @NotBlank @Size(max = 200) String pontoEncontroExterno,
        @Schema(description = "Minutos sem contato antes de acionar o resgate.", example = "60")
        @NotNull @Positive Integer tempoMaximoSemComunicacaoMin,
        @Schema(description = "Telefone para emergências.", example = "83999990000")
        @NotBlank @Size(max = 20) String telefoneEmergencia,
        @Schema(description = "Indica se a expedição exige equipe médica.", example = "true")
        @NotNull Boolean necessitaEquipeMedica) {
}

package many.studio.web_backend.mapper;

import many.studio.web_backend.dto.anamnese.AnamneseListResponse;
import many.studio.web_backend.dto.anamnese.AnamneseResponse;
import many.studio.web_backend.entity.Anamnese;
import org.springframework.beans.BeanUtils;

import java.util.Arrays;
import java.util.List;

public class AnamneseMapper {

    public static String juntarEstadoCutaneo(List<String> estadoCutaneo) {
        if (estadoCutaneo == null) {
            return null;
        }
        return String.join(",", estadoCutaneo);
    }

    public static List<String> separarEstadoCutaneo(String estadoCutaneo) {
        if (estadoCutaneo == null || estadoCutaneo.isBlank()) {
            return null;
        }
        return Arrays.asList(estadoCutaneo.split(","));
    }

    public static AnamneseResponse toResponse(Anamnese anamnese){
        AnamneseResponse anamneseResponse = new AnamneseResponse();

        BeanUtils.copyProperties(anamnese, anamneseResponse, "estadoCutaneo");
        anamneseResponse.setId(anamnese.getId());
        anamneseResponse.setClienteId(anamnese.getCliente().getId());
        anamneseResponse.setNomeCliente(anamnese.getCliente().getNome());
        anamneseResponse.setFotoUrl(anamnese.getCliente().getFotoUrl());
        anamneseResponse.setEstadoCutaneo(separarEstadoCutaneo(anamnese.getEstadoCutaneo()));

        return anamneseResponse;
    }

    public static AnamneseListResponse toListResponse(Anamnese anamnese){
        AnamneseListResponse anamneseListResponse = new AnamneseListResponse();

        anamneseListResponse.setId(anamnese.getId());
        anamneseListResponse.setNomeCliente(anamnese.getCliente().getNome());
        anamneseListResponse.setTelefoneCliente(anamnese.getCliente().getTelefone());
        anamneseListResponse.setFotoUrl(anamnese.getCliente().getFotoUrl());

        return anamneseListResponse;
    }

}

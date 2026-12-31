
package ec.edu.uce.hydrovolt.dto.embalse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/**
 * Representa los datos de precipitacion recibidos
 * desde la API de Open-Meteo.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenMeteoResponse(
        Daily daily
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Daily(
            List<String> time,

            @JsonProperty("precipitation_sum")
            List<BigDecimal> precipitationSum
    ) {
    }
}

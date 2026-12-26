package com.client.proxy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.client.data.Assignment;
import com.client.data.AssignmentRequest;
import com.client.data.Credentials;
import com.client.data.Dumpster;
import com.client.data.DumpsterUsage;
import com.client.data.RecyclingPlant;

@Service
public class RestClientServiceProxy implements IEcoembesServiceProxy {

	private final RestClient restClient;
	private final String apiBaseUrl;

	public RestClientServiceProxy(RestClient restClient, @Value("${api.base.url}") String apiBaseUrl) {
		this.restClient = restClient;
		this.apiBaseUrl = apiBaseUrl;
	}

	@Override
	public String login(Credentials credentials) {
		return execute(() -> restClient.post()
				.uri(apiBaseUrl + "/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.body(credentials)
				.retrieve()
				.body(String.class),
				Map.of(401, "Email o contraseña incorrectos"));
	}

	@Override
	public void logout(String token) {
		execute(() -> restClient.post()
				.uri(apiBaseUrl + "/auth/logout")
				.contentType(MediaType.TEXT_PLAIN)
				.body(token)
				.retrieve()
				.toBodilessEntity(),
				Map.of());
	}

	@Override
	public List<Dumpster> getDumpsters(String token) {
		return execute(() -> restClient.get()
				.uri(apiBaseUrl + "/dumpsters?token={token}", token)
				.retrieve()
				.body(new ParameterizedTypeReference<List<Dumpster>>() {
				}),
				Map.of());
	}

	@Override
	public void createDumpster(String token, Dumpster dumpster) {
		execute(() -> restClient.post()
				.uri(apiBaseUrl + "/dumpsters/create?token={token}", token)
				.contentType(MediaType.APPLICATION_JSON)
				.body(dumpster)
				.retrieve()
				.toBodilessEntity(),
				Map.of(400, "Datos del dumpster no válidos",
						409, "Ya existe un dumpster con ese identificador"));
	}

	@Override
	public List<DumpsterUsage> getUsage(String token, int dumpsterId, LocalDate startDate, LocalDate endDate) {
		return execute(() -> restClient.get()
				.uri(apiBaseUrl + "/dumpsters/usage?token={token}&dumpsterId={id}&startDate={start}&endDate={end}",
						token, dumpsterId, startDate, endDate)
				.retrieve()
				.body(new ParameterizedTypeReference<List<DumpsterUsage>>() {
				}),
				Map.of(400, "Rango de fechas no válido",
						404, "El dumpster no existe"));
	}

	@Override
	public List<Dumpster> getStatus(String token, int postalCode, LocalDate date) {
		return execute(() -> restClient.get()
				.uri(apiBaseUrl + "/dumpsters/status?token={token}&postalCode={postalCode}&date={date}",
						token, postalCode, date)
				.retrieve()
				.body(new ParameterizedTypeReference<List<Dumpster>>() {
				}),
				Map.of(400, "Código postal o fecha no válidos"));
	}

	@Override
	public List<RecyclingPlant> getCapacities(String token, LocalDate date) {
		return execute(() -> restClient.get()
				.uri(apiBaseUrl + "/recyclingplants/capacity?token={token}&date={date}", token, date)
				.retrieve()
				.body(new ParameterizedTypeReference<List<RecyclingPlant>>() {
				}),
				Map.of(400, "Fecha no válida"));
	}

	@Override
	public Assignment assign(String token, AssignmentRequest request) {
		return execute(() -> restClient.post()
				.uri(apiBaseUrl + "/recyclingplants/assignments?token={token}", token)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.retrieve()
				.body(Assignment.class),
				Map.of(400, "Selecciona dumpsters con contenedores y sin repetir",
						404, "La planta o alguno de los dumpsters no existe",
						409, "La planta no tiene capacidad suficiente",
						502, "El servidor de la planta no responde"));
	}

	// Ejecuta la petición y traduce los errores a RuntimeException
	private <T> T execute(Supplier<T> call, Map<Integer, String> messages) {
		try {
			return call.get();
		} catch (RestClientResponseException e) {
			int status = e.getStatusCode().value();
			String fallback = status == 401
					? "Sesión no válida, vuelve a iniciar sesión"
					: "Error del servidor (HTTP " + status + ")";
			throw new RuntimeException(messages.getOrDefault(status, fallback), e);
		} catch (ResourceAccessException e) {
			throw new RuntimeException("No se puede conectar con el servidor de Ecoembes", e);
		} catch (RestClientException e) {
			throw new RuntimeException("Respuesta no válida del servidor de Ecoembes", e);
		}
	}
}

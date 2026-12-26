package com.ecoembes.gateaway;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ecoembes.exception.PlantCommunicationException;
import com.ecoembes.exception.InsufficientCapacityException;

@Component
public class ContSocketGateaway implements IRecyclingPlantGateaway {

	private static final int TIMEOUT_MS = 5000;

	// Los rellena Spring al arrancar, desde application.properties
	private static String configuredHost;
	private static int configuredPort;

	private final String host;
	private final int port;

	@Value("${contsocket.host}")
	void setConfiguredHost(String value) {
		configuredHost = value;
	}

	@Value("${contsocket.port}")
	void setConfiguredPort(int value) {
		configuredPort = value;
	}

	public ContSocketGateaway() {
		this.host = configuredHost;
		this.port = configuredPort;
	}

	@Override
	public Optional<Integer> getAvailableCapacity(LocalDate date) {
		try {
			String[] r = send("GET_CAPACITY;" + date).split(";");
			if (r.length == 2 && r[0].equals("OK")) {
				int cap = Integer.parseInt(r[1].trim());
				return cap >= 0 ? Optional.of(cap) : Optional.empty();
			}
			return Optional.empty();
		} catch (Exception e) {
			return Optional.empty();
		}
	}

	@Override
	public void notifyPlant(LocalDate date, int numDumpsters, int numContainers, List<Integer> ids) {
		String idList = ids == null ? "" : ids.stream().map(String::valueOf).collect(Collectors.joining(","));
		String request = "NOTIFY;" + date + ";" + numDumpsters + ";" + numContainers + ";" + idList;

		try {
			String[] r = send(request).split(";");

			if (r[0].equals("OK")) {
				return;
			}
			if (r.length >= 2 && r[1].equals("409")) {
			
				throw new InsufficientCapacityException("The plant does not have enough capacity");
			}
			throw new PlantCommunicationException("ContSocket rejected the notification: " + String.join(";", r));

		} catch (IOException e) {
			throw new PlantCommunicationException("Could not notify ContSocket: " + e.getMessage(), e);
		}
	}


	private String send(String request) throws IOException {
		try (Socket socket = new Socket()) {
			socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
			socket.setSoTimeout(TIMEOUT_MS);

			PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
			BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

			out.println(request);
			String response = in.readLine();
			if (response == null) {
				throw new IOException("No response from ContSocket");
			}
			return response;
		}
	}
}
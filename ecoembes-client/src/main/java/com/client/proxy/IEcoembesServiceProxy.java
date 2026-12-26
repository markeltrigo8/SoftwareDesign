package com.client.proxy;

import java.time.LocalDate;
import java.util.List;

import com.client.data.Assignment;
import com.client.data.AssignmentRequest;
import com.client.data.Credentials;
import com.client.data.Dumpster;
import com.client.data.DumpsterUsage;
import com.client.data.RecyclingPlant;

public interface IEcoembesServiceProxy {

	String login(Credentials credentials);

	void logout(String token);

	List<Dumpster> getDumpsters(String token);

	void createDumpster(String token, Dumpster dumpster);

	List<DumpsterUsage> getUsage(String token, int dumpsterId, LocalDate startDate, LocalDate endDate);

	List<Dumpster> getStatus(String token, int postalCode, LocalDate date);

	List<RecyclingPlant> getCapacities(String token, LocalDate date);

	Assignment assign(String token, AssignmentRequest request);
}

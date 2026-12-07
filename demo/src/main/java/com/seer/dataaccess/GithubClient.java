package com.seer.dataaccess;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.Builder;
import java.util.List;

import com.seer.dto.ReleaseDto;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;

public class GithubClient {
    private final String envDir = "./src/main/resources/config";
    private final Dotenv dotenv = Dotenv.configure().directory(envDir).ignoreIfMalformed().ignoreIfMissing().load();
    private final String authToken = dotenv.get("GITHUB_TOKEN", "");

    public List<ReleaseDto> getReleases(String owner, String repo) {
        HttpClient client = HttpClient.newHttpClient();
        Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("https://api.github.com/repos/"+owner+"/"+repo+"/releases")).GET();
        if (!authToken.equals("")) builder = builder.header("Authorization", "Bearer " + authToken);
        HttpRequest request = builder.build();
        HttpResponse<String> response = null;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            System.err.println("Error while sending request: " + e.getMessage());
        } catch (InterruptedException e) {   
            System.err.println("Error while sending request: " + e.getMessage());
        }
        ObjectMapper mapper = new ObjectMapper();
        List<ReleaseDto> releases = null;
        try {
            if (response == null) return null;
            String body = response.body();
            if (body == null || body.isBlank()) return null;
            if (body.contains("API rate limit exceeded")) {
                System.err.println("Error while fetching releases: Github API rate limit was exceeded");
                return null;
            }
            releases = mapper.readValue(body, new TypeReference<List<ReleaseDto>>(){});
            return releases;
        } catch (JacksonException e) {
            System.err.println("Error while mapping values: " + e.getMessage());
        }

        return releases;
    
    }
}
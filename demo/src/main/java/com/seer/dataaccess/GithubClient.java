package com.seer.dataaccess;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.github.com/repos/"+owner+"/"+repo+"/releases"))
                .header("Authorization", "Bearer " + authToken)
                .GET()
                .build();
        HttpResponse<String> response = null;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            System.out.println("Error while sending request: " + e.getMessage());
        } catch (InterruptedException ex) {   
            System.getLogger(GithubClient.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        ObjectMapper mapper = new ObjectMapper();
        List<ReleaseDto> releases = null;
        try {
            if (response == null) return null;
            String body = response.body();
            long contentLength = response.headers().firstValueAsLong("Content-Length").orElse(0L);
            if (body == null || body.isBlank() || contentLength <= 2) return null;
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
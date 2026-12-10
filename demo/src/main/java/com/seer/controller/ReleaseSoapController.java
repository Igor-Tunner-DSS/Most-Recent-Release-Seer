package com.seer.controller;

import java.util.List;

import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import com.seer.dataaccess.GithubClient;
import com.seer.dto.ReleaseDto;
import com.seer.release.GetReleasesRequest;
import com.seer.release.GetReleasesResponse;
import com.seer.service.Utilities;

@Endpoint
public class ReleaseSoapController {
    private static final String NAMESPACE = "http://release.seer.com";
    private final Utilities utilities = new Utilities();
    
    @PayloadRoot(namespace=NAMESPACE, localPart="GetReleasesRequest")
    @ResponsePayload
    public GetReleasesResponse getReleases(@RequestPayload GetReleasesRequest req) {
        GetReleasesResponse res = new GetReleasesResponse();
        GithubClient client = new GithubClient();
        List<ReleaseDto> releases = client.getReleases(req.getOwner(), req.getRepo());
        
        if (releases == null) return res;
        int i = 0;
        for (ReleaseDto release : releases) {
            if (i == req.getLimit() && req.getLimit() != 0) break;
            res.getRelease().add(utilities.DtoToSOAPType(release));
            i++;
        }
        return res;
    }
}
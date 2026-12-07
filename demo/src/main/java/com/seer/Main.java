package com.seer;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import com.seer.dataaccess.GithubClient;
import com.seer.dataaccess.SQLiteClient;
import com.seer.dto.ReleaseDto;
import com.seer.dto.ResponseDto;
import com.seer.service.Formatter;
import com.seer.service.LocalCacher;


public class Main {
    private static final SQLiteClient db = new SQLiteClient("/demo/data/cache.db");
    private static final Scanner scanner = new Scanner(System.in);
    private static final GithubClient client = new GithubClient();
    
    // run command: mvn compile exec:java
    public static void main(String[] args) {
        System.out.println("\n\n\n<<<START OF Main PROGRAM>>>\n\n\n");

        System.out.print("Owner of repo to scan: ");
        String owner;
        int limit;
        
        try {
            owner = scanner.nextLine();
        } catch (NoSuchElementException e) {
            System.err.println("Scanner does not work in this environment.  \u001B[33mIf running from a docker build, remember to use the -i (interactive) and -t (TTY) flags along with the docker run command\u001B[0m.");
            return;
        }
        if (owner.equals("")) {
            owner = "Teyliu";
            // # Removed temporarily for testing
            // System.err.println("Please provide a repo owner");
            // return;
        }
        System.out.print("Repo to scan (owner = " + owner + "): ");
        String repo;
        try {
            repo = scanner.nextLine();
        } catch (NoSuchElementException e) {
            System.err.println("Quitting...");
            return;
        }
        if (repo.equals("")) {
            repo = "PVZF-Translation";
            // # Removed temporarily for testing
            // System.err.println("Please provide a repo");
            // return;
        }
        System.out.print("Limit of releases to show from latest to oldest (default = 1): ");
        
        String n;
        try {
            n = scanner.nextLine();
        } catch (NoSuchElementException e) {
            System.err.println("Quitting...");
            return;
        }
        if (n.equals("")) {
            limit = 1;
        }
        else {
            try {
                limit = Integer.parseInt(n);
            } catch (NumberFormatException e) {
                System.err.println("ERROR: Could not parse the provided integer ");
                return;
            }
        }
        List<ReleaseDto> releases = client.getReleases(owner, repo);
        if (releases == null) {
            System.out.println("No releases to be found!");
            return;
        }
        System.out.println("");
        printSeparator();
        ResponseDto response = new ResponseDto(owner, repo, releases, Instant.now(), limit);
        Formatter.prettyPrintBody(response);

        try {
            db.initSchema();
            LocalCacher cacher = new LocalCacher(db);
            cacher.cache(response);
            // List<ResponseDto> cache = cacher.loadCache();
            // for (ResponseDto cachedResponse : cache) {
            //     System.out.println("");
            //     
            //     printSeparator();
            //     
            //     System.out.println("");
            //     Formatter.prettyPrintBody(cachedResponse);
            //     System.out.println("");
            //     
            //     printSeparator();
            //     
            //     System.out.println("");
            // }
        } catch (SQLException e) {
            System.err.println("Error while caching response: " + e.getMessage());
        }
        System.out.println("\n\n\n<<<END OF Main PROGRAM>>>\n\n\n");
    }

    private static void printSeparator() {
        System.out.println("-------------------------------------------");
        System.out.println("+ + + + + + + + + + + + + + + + + + + + + +");
        System.out.println("-------------------------------------------");
    }
}
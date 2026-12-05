package com.seer;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import com.seer.dataaccess.GithubClient;
import com.seer.dto.ReleaseDto;

public class Main {
    // run command: mvn compile exec:java
    public static void main(String[] args) {
        System.out.println("\n\n\n<<<START OF Main PROGRAM>>>\n\n\n");

        Scanner scanner = new Scanner(System.in);
        GithubClient client = new GithubClient();
        System.out.print("Owner of repo to scan: ");
        String owner = "";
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
        String repo = scanner.nextLine();
        if (repo.equals("")) {
            repo = "PVZF-Translation";
            // # Removed temporarily for testing
            // System.err.println("Please provide a repo");
            // return;
        }
        List<ReleaseDto> releases = client.getReleases(owner, repo);
        if (releases == null) {
            System.out.println("No releases to be found!");
            return;
        }
        System.out.println("Program has found " + releases.size() + " release(s)!");
        for (int i = 0; i < releases.size(); i++) {
            System.out.println(releases.get(i));
        }

        System.out.println("\n\n\n<<<END OF Main PROGRAM>>>\n\n\n");
    }
}
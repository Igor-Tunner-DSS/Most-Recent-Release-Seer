package com.seer;

import java.util.List;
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
        String owner = scanner.nextLine();
        System.out.print("Repo to scan (owner = " + owner + "): ");
        String repo = scanner.nextLine();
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
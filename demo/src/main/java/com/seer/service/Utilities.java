package com.seer.service;

import java.time.Instant;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

import com.seer.dto.AssetDto;
import com.seer.dto.AuthorDto;
import com.seer.dto.ReleaseDto;
import com.seer.release.AssetType;
import com.seer.release.AuthorType;
import com.seer.release.ReleaseType;

public class Utilities {
    public ReleaseType DtoToSOAPType(ReleaseDto release) {
        ReleaseType sRelease = new ReleaseType();
        AuthorType sAuthor = buildAuthor(release.author());
        
        sRelease.setAuthor(sAuthor);
        for (AssetDto asset : release.assets()) {
            AssetType sAsset = new AssetType();
            sAsset.setContentType(asset.contentType());
            sAsset.setId(asset.id());
            sAsset.setDownloadUrl(asset.downloadUrl());
            sAsset.setFileName(asset.fileName());
            sAsset.setSizeBytes(asset.sizeBytes());

            sRelease.getAsset().add(sAsset);
        }
        sRelease.setDescription(release.description());
        sRelease.setHtmlUrl(release.htmlUrl());
        sRelease.setId(release.id());
        sRelease.setName(release.name());
        sRelease.setPublishedAt(instantToXMLCal(release.publishedAt()));
        sRelease.setTagName(release.tagName());
        
        return sRelease;
    }

    private AuthorType buildAuthor(AuthorDto author) {
        AuthorType sAuthor = new AuthorType();
        sAuthor.setId(author.id());
        sAuthor.setLoginName(author.loginName());
        sAuthor.setProfileUrl(author.profileUrl());
        sAuthor.setAvatarUrl(author.avatarUrl());

        return sAuthor;
    }

    private XMLGregorianCalendar instantToXMLCal(Instant instant) {
        try {
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(instant.toString());
        } catch (DatatypeConfigurationException e) {
            System.err.println(e.getMessage());
            return null;
        }
    }
}
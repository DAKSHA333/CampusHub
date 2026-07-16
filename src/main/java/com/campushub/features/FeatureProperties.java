package com.campushub.features;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Environment-overridable Release 1 feature toggles.
 */
@Component
@ConfigurationProperties(prefix = "app.features")
public class FeatureProperties {

    private boolean notes = true;
    private boolean events = true;
    private boolean marketplace = true;
    private boolean community;
    private boolean confessions;
    private boolean resumeBuilder;
    private boolean lostAndFound;
    private boolean aiSummaries;
    private boolean semanticSearch;
    private boolean notifications;

    public boolean isNotes() {
        return notes;
    }

    public void setNotes(boolean notes) {
        this.notes = notes;
    }

    public boolean isEvents() {
        return events;
    }

    public void setEvents(boolean events) {
        this.events = events;
    }

    public boolean isMarketplace() {
        return marketplace;
    }

    public void setMarketplace(boolean marketplace) {
        this.marketplace = marketplace;
    }

    public boolean isCommunity() {
        return community;
    }

    public void setCommunity(boolean community) {
        this.community = community;
    }

    public boolean isConfessions() {
        return confessions;
    }

    public void setConfessions(boolean confessions) {
        this.confessions = confessions;
    }

    public boolean isResumeBuilder() {
        return resumeBuilder;
    }

    public void setResumeBuilder(boolean resumeBuilder) {
        this.resumeBuilder = resumeBuilder;
    }

    public boolean isLostAndFound() {
        return lostAndFound;
    }

    public void setLostAndFound(boolean lostAndFound) {
        this.lostAndFound = lostAndFound;
    }

    public boolean isAiSummaries() {
        return aiSummaries;
    }

    public void setAiSummaries(boolean aiSummaries) {
        this.aiSummaries = aiSummaries;
    }

    public boolean isSemanticSearch() {
        return semanticSearch;
    }

    public void setSemanticSearch(boolean semanticSearch) {
        this.semanticSearch = semanticSearch;
    }

    public boolean isNotifications() {
        return notifications;
    }

    public void setNotifications(boolean notifications) {
        this.notifications = notifications;
    }
}

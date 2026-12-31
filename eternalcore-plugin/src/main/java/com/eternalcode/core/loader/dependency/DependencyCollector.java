package com.eternalcode.core.loader.dependency;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class DependencyCollector {

    private final LinkedHashMap<String, Dependency> fullScannedDependencies = new LinkedHashMap<>();
    private final Map<String, List<Set<DependencyExclusion>>> scannedExclusions = new HashMap<>();

    public synchronized boolean hasScannedDependency(Dependency dependency) {
        Dependency scanned = this.fullScannedDependencies.get(dependency.getGroupArtifactId());
        if (scanned == null) {
            return false;
        }

        if (scanned.isBom() && !dependency.isBom()) {
            return false;
        }

        return scanned.getVersion().equals(dependency.getVersion()) || scanned.isNewerThan(dependency);
    }

    public synchronized Optional<Dependency> claimForScan(Dependency dependency, Set<DependencyExclusion> exclusions) {
        if (dependency.isBom()) {
            if (!this.hasScannedDependency(dependency)) {
                this.addScannedDependency(dependency);
            }
            return Optional.empty();
        }

        if (!this.shouldScan(dependency, exclusions)) {
            return Optional.empty();
        }

        Dependency updatedDependency = this.addScannedDependency(dependency);
        if (updatedDependency.isBom()) {
            return Optional.empty();
        }

        this.markScanned(updatedDependency, exclusions);
        return Optional.of(updatedDependency);
    }

    private boolean shouldScan(Dependency dependency, Set<DependencyExclusion> exclusions) {
        if (!this.hasScannedDependency(dependency)) {
            return true;
        }

        List<Set<DependencyExclusion>> previousExclusions = this.scannedExclusions.get(dependency.getGroupArtifactId());
        if (previousExclusions == null) {
            return true;
        }

        for (Set<DependencyExclusion> previous : previousExclusions) {
            if (exclusions.containsAll(previous)) {
                return false;
            }
        }

        return true;
    }

    private void markScanned(Dependency dependency, Set<DependencyExclusion> exclusions) {
        this.scannedExclusions
            .computeIfAbsent(dependency.getGroupArtifactId(), key -> new ArrayList<>())
            .add(exclusions);
    }

    public synchronized Dependency addScannedDependency(Dependency dependency) {
        Dependency current = this.fullScannedDependencies.get(dependency.getGroupArtifactId());

        if (current == null) {
            this.fullScannedDependencies.put(dependency.getGroupArtifactId(), dependency);
            return dependency;
        }

        if (!current.isBom() || !dependency.isBom()) {
            current = current.asNotBom();
            dependency = dependency.asNotBom();
        }

        boolean isNewer = dependency.isNewerThan(current);
        Dependency resolved = isNewer ? dependency : current;
        if (isNewer) {
            this.scannedExclusions.remove(dependency.getGroupArtifactId());
        }
        this.fullScannedDependencies.put(dependency.getGroupArtifactId(), resolved);
        return resolved;
    }

    public void addScannedDependencies(Collection<Dependency> dependencies) {
        for (Dependency dependency : dependencies) {
            this.addScannedDependency(dependency);
        }
    }

    public synchronized Collection<Dependency> getScannedDependencies() {
        return this.fullScannedDependencies.values().stream()
            .filter(dependency -> !dependency.isBom())
            .toList();
    }

}

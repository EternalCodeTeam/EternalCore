package com.eternalcode.core.loader.dependency;

import java.util.Objects;

public record DependencyExclusion(String groupId, String artifactId) {

    public DependencyExclusion {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(artifactId, "artifactId");
    }

    public boolean matches(Dependency dependency) {
        boolean groupMatches = "*".equals(this.groupId) || this.groupId.equals(dependency.getGroupId());
        boolean artifactMatches = "*".equals(this.artifactId) || this.artifactId.equals(dependency.getArtifactId());
        return groupMatches && artifactMatches;
    }

}

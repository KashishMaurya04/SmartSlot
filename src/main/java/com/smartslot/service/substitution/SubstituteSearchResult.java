package com.smartslot.service.substitution;

import java.util.List;

public record SubstituteSearchResult(
        List<EligibleSubstitute> eligible, List<RejectedSubstitute> rejected) {

    public SubstituteSearchResult {
        eligible = List.copyOf(eligible);
        rejected = List.copyOf(rejected);
    }
}
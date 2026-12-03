package com.codegym.bds_backend.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.codegym.bds_backend.common.util.LikeEscaper;
import org.junit.jupiter.api.Test;

class LikeEscaperTest {

    @Test
    void shouldEscapeWildcardsAndEscapeCharacter() {
        assertThat(LikeEscaper.escape("50%_a!")).isEqualTo("50!%!_a!!");
    }

    @Test
    void shouldBuildTrimmedLowerCaseContainsPattern() {
        assertThat(LikeEscaper.containsPattern("  GD5_0 ")).isEqualTo("%gd5!_0%");
    }
}

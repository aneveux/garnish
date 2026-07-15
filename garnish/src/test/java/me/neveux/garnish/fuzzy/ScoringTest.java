/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static me.neveux.garnish.fuzzy.Scoring.BONUS_BOUNDARY_DELIMITER;
import static me.neveux.garnish.fuzzy.Scoring.BONUS_BOUNDARY_WHITE;
import static me.neveux.garnish.fuzzy.Scoring.BONUS_CAMEL_123;
import static me.neveux.garnish.fuzzy.Scoring.CHAR_DELIMITER;
import static me.neveux.garnish.fuzzy.Scoring.CHAR_DIGIT;
import static me.neveux.garnish.fuzzy.Scoring.CHAR_LOWER;
import static me.neveux.garnish.fuzzy.Scoring.CHAR_UPPER;
import static me.neveux.garnish.fuzzy.Scoring.CHAR_WHITE;
import static me.neveux.garnish.fuzzy.Scoring.bonusFor;
import static me.neveux.garnish.fuzzy.Scoring.charClass;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Scoring")
class ScoringTest {

    @Nested
    @DisplayName("charClass()")
    class CharClassification {

        @Test
        @DisplayName("classifies delimiter chars /,:;| as CHAR_DELIMITER")
        void charClass_classifiesDelimiterChars() {
            assertThat(charClass('/')).isEqualTo(CHAR_DELIMITER);
            assertThat(charClass(',')).isEqualTo(CHAR_DELIMITER);
            assertThat(charClass(':')).isEqualTo(CHAR_DELIMITER);
            assertThat(charClass(';')).isEqualTo(CHAR_DELIMITER);
            assertThat(charClass('|')).isEqualTo(CHAR_DELIMITER);
        }

        @Test
        @DisplayName("classifies non-ASCII whitespace U+2003 (em-space) as CHAR_WHITE")
        void charClass_classifiesNonAsciiWhitespace() {
            // U+2003 EM SPACE — Character.isWhitespace() returns true
            assertThat(charClass(0x2003)).isEqualTo(CHAR_WHITE);
        }

        @Test
        @DisplayName("classifies non-ASCII letters by their case")
        void charClass_classifiesNonAsciiLetters() {
            // ü (U+00FC) — lowercase Latin with umlaut
            assertThat(charClass('ü')).isEqualTo(CHAR_LOWER);
            // Ü (U+00DC) — uppercase Latin with umlaut
            assertThat(charClass('Ü')).isEqualTo(CHAR_UPPER);
        }

        @Test
        @DisplayName("classifies Arabic-Indic digit ٠ (U+0660) as CHAR_DIGIT")
        void charClass_classifiesNonAsciiDigit() {
            // U+0660 ARABIC-INDIC DIGIT ZERO — Character.isDigit() returns true
            assertThat(charClass(0x0660)).isEqualTo(CHAR_DIGIT);
        }
    }

    @Nested
    @DisplayName("bonusFor()")
    class BonusComputation {

        @Test
        @DisplayName("CHAR_DELIMITER → word char gives BONUS_BOUNDARY_DELIMITER")
        void bonusFor_delimiterToWordChar_givesBoundaryDelimiterBonus() {
            assertThat(bonusFor(CHAR_DELIMITER, CHAR_LOWER)).isEqualTo(BONUS_BOUNDARY_DELIMITER);
            assertThat(bonusFor(CHAR_DELIMITER, CHAR_UPPER)).isEqualTo(BONUS_BOUNDARY_DELIMITER);
            assertThat(bonusFor(CHAR_DELIMITER, CHAR_DIGIT)).isEqualTo(BONUS_BOUNDARY_DELIMITER);
        }

        @Test
        @DisplayName("CHAR_LOWER → CHAR_DIGIT gives BONUS_CAMEL_123")
        void bonusFor_lowerToDigit_givesCamelBonus() {
            assertThat(bonusFor(CHAR_LOWER, CHAR_DIGIT)).isEqualTo(BONUS_CAMEL_123);
        }

        @Test
        @DisplayName("CHAR_UPPER → CHAR_DIGIT gives BONUS_CAMEL_123")
        void bonusFor_upperToDigit_givesCamelBonus() {
            assertThat(bonusFor(CHAR_UPPER, CHAR_DIGIT)).isEqualTo(BONUS_CAMEL_123);
        }

        @Test
        @DisplayName("CHAR_WHITE → CHAR_UPPER gives BONUS_BOUNDARY_WHITE")
        void bonusFor_whiteToUpper_givesBoundaryWhiteBonus() {
            assertThat(bonusFor(CHAR_WHITE, CHAR_UPPER)).isEqualTo(BONUS_BOUNDARY_WHITE);
        }

        @Test
        @DisplayName("CHAR_DIGIT → CHAR_LOWER gives 0 (baseline regression)")
        void bonusFor_digitToLower_givesZero() {
            assertThat(bonusFor(CHAR_DIGIT, CHAR_LOWER)).isZero();
        }
    }
}

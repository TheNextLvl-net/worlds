package net.thenextlvl.worlds.model;

import net.thenextlvl.i18n.ResourceMigrator;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@NullMarked
public final class MessageMigrator implements ResourceMigrator {
    private final Set<MigrationRule> rules = Set.of(
            new MigrationRule(Locale.US, "world.list.unimported",
                    Matcher.equals("<gray><tree></gray> <dark_red><world></dark_red>"),
                    Mutation.append(" <dark_gray>(<dimension>)</dark_gray>")),
            new MigrationRule(Locale.GERMANY, "world.list.unimported",
                    Matcher.equals("<gray><tree></gray> <dark_red><world></dark_red>"),
                    Mutation.append(" <dark_gray>(<dimension>)</dark_gray>")),

            singularTimeUnits(Locale.US, "world.backup.list.entry"),
            singularTimeUnits(Locale.US, "world.backup.prune.empty"),
            singularTimeUnits(Locale.US, "world.backup.prune.success"),
            singularTimeUnits(Locale.GERMANY, "world.backup.list.entry"),
            singularTimeUnits(Locale.GERMANY, "world.backup.prune.empty"),
            singularTimeUnits(Locale.GERMANY, "world.backup.prune.success")
    );

    @Override
    public @Nullable Migration migrate(final Locale locale, final String key, final String message) {
        return rules.stream().filter(rule -> rule.key().equals(key))
                .filter(rule -> rule.locale().equals(locale))
                .filter(rule -> rule.matcher().matches(message))
                .findAny()
                .map(rule -> rule.mutation().apply(message))
                .map(string -> new Migration(key, string))
                .orElse(null);
    }

    private static MigrationRule singularTimeUnits(final Locale locale, final String key) {
        return new MigrationRule(locale, key, TimeUnits::isLegacy, Mutation.singularTimeUnits());
    }

    private record MigrationRule(Locale locale, String key, Matcher matcher, Mutation mutation) {
    }

    @FunctionalInterface
    private interface Matcher {
        boolean matches(String message);

        static Matcher equals(final String match) {
            return message -> message.equals(match);
        }
    }

    @FunctionalInterface
    private interface Mutation {
        String apply(String message);

        static Mutation append(final String replacement) {
            return message -> message + replacement;
        }

        /**
         * Migrates the {@code timeunit} choice from plural-only units ({@code 0-6})
         * to alternating singular and plural units ({@code 0-13}).
         * <p>
         * Known default patterns are replaced with their singular-aware counterparts,
         * customized patterns keep their wording by using it for both forms.
         */
        static Mutation singularTimeUnits() {
            return message -> {
                final var matcher = TimeUnits.LEGACY.matcher(message);
                final var result = new StringBuilder();
                while (matcher.find()) {
                    final var replacement = TimeUnits.DEFAULTS.getOrDefault(matcher.group(1), TimeUnits.duplicate(matcher));
                    matcher.appendReplacement(result, java.util.regex.Matcher.quoteReplacement("<timeunit:'" + replacement + "'>"));
                }
                return matcher.appendTail(result).toString();
            };
        }
    }

    private static final class TimeUnits {
        private static final Pattern LEGACY = Pattern.compile(
                "<timeunit:'(0#([^|']*)\\|1#([^|']*)\\|2#([^|']*)\\|3#([^|']*)\\|4#([^|']*)\\|5#([^|']*)\\|6#([^|']*))'>"
        );

        private static final Map<String, String> DEFAULTS = Map.of(
                "0#years|1#months|2#weeks|3#days|4#hours|5#minutes|6#seconds",
                "0#year|1#years|2#month|3#months|4#week|5#weeks|6#day|7#days|8#hour|9#hours|10#minute|11#minutes|12#second|13#seconds",
                
                "0#jahre|1#monate|2#wochen|3#tage|4#stunden|5#minuten|6#sekunden",
                "0#Jahr|1#Jahre|2#Monat|3#Monate|4#Woche|5#Wochen|6#Tag|7#Tage|8#Stunde|9#Stunden|10#Minute|11#Minuten|12#Sekunde|13#Sekunden",
                
                "0#jahren|1#monaten|2#wochen|3#tagen|4#stunden|5#minuten|6#sekunden",
                "0#Jahr|1#Jahren|2#Monat|3#Monaten|4#Woche|5#Wochen|6#Tag|7#Tagen|8#Stunde|9#Stunden|10#Minute|11#Minuten|12#Sekunde|13#Sekunden"
        );

        private static boolean isLegacy(final String message) {
            return LEGACY.matcher(message).find();
        }

        private static String duplicate(final java.util.regex.Matcher matcher) {
            final var builder = new StringBuilder();
            for (var unit = 0; unit < 7; unit++) {
                final var word = matcher.group(unit + 2);
                if (unit > 0) builder.append('|');
                builder.append(unit * 2).append('#').append(word)
                        .append('|').append(unit * 2 + 1).append('#').append(word);
            }
            return builder.toString();
        }
    }
}

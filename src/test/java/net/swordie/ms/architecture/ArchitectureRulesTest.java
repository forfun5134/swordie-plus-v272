package net.swordie.ms.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import net.swordie.ms.handlers.Handler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

public class ArchitectureRulesTest {
    private static final String ROOT = "net.swordie.ms";
    private static final Pattern PER_PLAYER_NAME = Pattern.compile("(?i)char|chr|player|owner|user|account|session|client");
    private static final Pattern OWNER_PACKAGES = Pattern.compile("net[.]swordie[.]ms[.](client[.]character[.]Char|client[.]User|client[.]Account|client[.]Client|world[.].*|socialbot[.].*)");
    private static final Pattern BLOCKING_OWNERS = Pattern.compile(
            "java[.]sql[.].*|javax[.]persistence[.].*|org[.]hibernate[.].*|java[.]io[.]File.*|java[.]nio[.]file[.].*|"
                    + "java[.]net[.]http[.].*|java[.]net[.]HttpURLConnection|java[.]net[.]URL|net[.]swordie[.]ms[.]connection[.]db[.].*");

    private static JavaClasses classes;

    @BeforeClass
    public static void importMain() {
        classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages(ROOT);
    }

    @AfterClass
    public static void releaseMain() {
        classes = null;
    }

    private static DescribedPredicate<JavaField> perPlayerStatic() {
        return new DescribedPredicate<JavaField>("a static map, set or list holding per-player state") {
            @Override
            public boolean test(JavaField f) {
                if (!f.getModifiers().contains(JavaModifier.STATIC) || f.getName().equals("$VALUES")) {
                    return false;
                }
                if (f.getRawType().isPrimitive() || f.getRawType().isArray() || !PER_PLAYER_NAME.matcher(f.getName()).find()
                        || OWNER_PACKAGES.matcher(f.getOwner().getName()).matches()) {
                    return false;
                }
                Class<?> type = f.getRawType().reflect();
                return Map.class.isAssignableFrom(type) || Collection.class.isAssignableFrom(type);
            }
        };
    }

    private static DescribedPredicate<JavaMethod> handler() {
        return new DescribedPredicate<JavaMethod>("a @Handler method") {
            @Override
            public boolean test(JavaMethod m) {
                return m.isAnnotatedWith(Handler.class);
            }
        };
    }

    private static boolean blocking(JavaCall<?> c) {
        JavaClass owner = c.getTargetOwner();
        if (owner.getName().equals("java.lang.Thread") && c.getName().equals("sleep")) {
            return true;
        }
        return BLOCKING_OWNERS.matcher(owner.getName()).matches();
    }

    private static boolean rawInput(JavaCall<?> c) {
        JavaClass owner = c.getTargetOwner();
        if (owner.getPackageName().startsWith("net.swordie.ms.handlers") || owner.getPackageName().startsWith("net.swordie.ms.connection.packet")
                || !owner.getPackageName().startsWith(ROOT)) {
            return false;
        }
        for (JavaClass p : c.getTarget().getRawParameterTypes()) {
            if (p.getName().equals("net.swordie.ms.connection.InPacket") || p.getName().equals("[B")) {
                return true;
            }
        }
        return false;
    }

    private static ArchRule handlerCalls(String why, Predicate<JavaCall<?>> bad) {
        return FreezingArchRule.freeze(methods().that(handler()).should(new ArchCondition<JavaMethod>(why) {
            @Override
            public void check(JavaMethod m, ConditionEvents events) {
                for (JavaCall<?> c : m.getCallsFromSelf()) {
                    if (bad.test(c)) {
                        events.add(SimpleConditionEvent.violated(m, m.getFullName() + " calls "
                                + c.getTargetOwner().getName() + "." + c.getName() + " (" + c.getSourceCodeLocation() + ")"));
                    }
                }
            }
        }));
    }

    @Test
    public void perPlayerStateLivesOnChar() {
        FreezingArchRule.freeze(fields().that(perPlayerStatic()).should(new ArchCondition<JavaField>(
                "not exist: per-player state belongs on Char") {
            @Override
            public void check(JavaField f, ConditionEvents events) {
                events.add(SimpleConditionEvent.violated(f, f.getFullName() + " is static per-player state"));
            }
        })).check(classes);
    }

    @Test
    public void handlersDoNotBlock() {
        handlerCalls("not call Thread.sleep, the database, files or HTTP", ArchitectureRulesTest::blocking).check(classes);
    }

    @Test
    public void handlersDoNotPassRawPacketsIntoLogic() {
        handlerCalls("not pass InPacket or byte[] into logic classes", ArchitectureRulesTest::rawInput).check(classes);
    }
}

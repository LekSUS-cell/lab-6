package fitness.lab6;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// Блок A32 рассчитывает новый вес по действующему плану.
public final class TrainingLoadCalculator {
    public enum Direction {
        INCREASE, KEEP, DECREASE
    }

    public record Exercise(String id, String title, BigDecimal currentKg) {
        public Exercise {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(title, "title");
            nonNegative(currentKg, "currentKg");
        }
    }

    public record Signal(
            boolean difficultyReported,
            Direction direction,
            BigDecimal requestedStepKg
    ) {
        public Signal {
            Objects.requireNonNull(direction, "direction");
            nonNegative(requestedStepKg, "requestedStepKg");
        }
    }

    public record Limits(Set<String> forbiddenIds, BigDecimal maxStepKg) {
        public Limits {
            forbiddenIds = Set.copyOf(forbiddenIds);
            nonNegative(maxStepKg, "maxStepKg");
        }
    }

    public record Recommendation(
            Exercise exercise,
            BigDecimal changeKg,
            BigDecimal nextKg,
            String reason,
            boolean reviewRequired
    ) {}

    public record Result(List<Recommendation> recommendations, List<Exercise> excluded) {
        public Result {
            recommendations = List.copyOf(recommendations);
            excluded = List.copyOf(excluded);
        }
    }

    public Result calculate(
            List<Exercise> currentPlan,
            Map<String, Signal> planningData,
            Limits limits
    ) {
        List<Exercise> plan = List.copyOf(currentPlan);
        Map<String, Signal> signals = Map.copyOf(planningData);
        Objects.requireNonNull(limits, "limits");
        if (new HashSet<>(plan.stream().map(Exercise::id).toList()).size() != plan.size()) {
            throw new IllegalArgumentException("Идентификаторы упражнений плана должны быть уникальными.");
        }

        PlanSelection selection = selectExercises(plan, limits);
        List<Recommendation> recommendations = new ArrayList<>();
        for (Exercise exercise : selection.allowed()) {
            Signal signal = signals.get(exercise.id());
            Decision decision = chooseDirection(signal);
            BigDecimal changeKg = limitStep(exercise, signal, decision, limits);
            recommendations.add(calculateNextLoad(exercise, changeKg, decision));
        }
        return new Result(recommendations, selection.excluded());
    }

    // A321. Исключаем запрещённые упражнения.
    private PlanSelection selectExercises(List<Exercise> plan, Limits limits) {
        List<Exercise> allowed = new ArrayList<>();
        List<Exercise> excluded = new ArrayList<>();
        for (Exercise exercise : plan) {
            if (limits.forbiddenIds().contains(exercise.id())) {
                excluded.add(exercise);
            } else {
                allowed.add(exercise);
            }
        }
        return new PlanSelection(allowed, excluded);
    }

    // A322. Решаем, как изменить вес.
    private Decision chooseDirection(Signal signal) {
        if (signal == null) {
            return new Decision(Direction.KEEP, "Нет данных анализа. Требуется проверка тренером.", true);
        }
        if (!signal.difficultyReported()) {
            return new Decision(Direction.KEEP, "Нет оценки сложности. Требуется проверка тренером.", true);
        }
        return switch (signal.direction()) {
            case INCREASE -> new Decision(Direction.INCREASE, "Анализ предлагает повысить вес.", false);
            case KEEP -> new Decision(Direction.KEEP, "Анализ предлагает сохранить вес.", false);
            case DECREASE -> new Decision(Direction.DECREASE, "Анализ предлагает снизить вес.", false);
        };
    }

    // A323. Учитываем допустимый шаг и текущий вес.
    private BigDecimal limitStep(Exercise exercise, Signal signal, Decision decision, Limits limits) {
        if (decision.direction() == Direction.KEEP) {
            return BigDecimal.ZERO;
        }
        BigDecimal step = signal.requestedStepKg().min(limits.maxStepKg());
        return decision.direction() == Direction.DECREASE
                ? step.min(exercise.currentKg()).negate()
                : step;
    }

    // A324. Считаем новый вес.
    private Recommendation calculateNextLoad(Exercise exercise, BigDecimal changeKg, Decision decision) {
        BigDecimal nextKg = exercise.currentKg().add(changeKg);
        return new Recommendation(exercise, changeKg, nextKg, decision.reason(), decision.reviewRequired());
    }

    private static void nonNegative(BigDecimal value, String field) {
        if (Objects.requireNonNull(value, field).signum() < 0) {
            throw new IllegalArgumentException(field + " должно быть неотрицательным.");
        }
    }

    private record PlanSelection(List<Exercise> allowed, List<Exercise> excluded) {}
    private record Decision(Direction direction, String reason, boolean reviewRequired) {}
}

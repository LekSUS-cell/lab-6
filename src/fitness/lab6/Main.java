package fitness.lab6;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fitness.lab6.TrainingLoadCalculator.Direction;
import fitness.lab6.TrainingLoadCalculator.Exercise;
import fitness.lab6.TrainingLoadCalculator.Limits;
import fitness.lab6.TrainingLoadCalculator.Signal;

public final class Main {
    public static void main(String[] args) {
        var plan = List.of(
                new Exercise("squat", "Присед", kg("100")),
                new Exercise("bench", "Жим", kg("80")),
                new Exercise("row", "Тяга в наклоне", kg("60")),
                new Exercise("deadlift", "Становая тяга", kg("120"))
        );

        // В приложении эти данные поступают из A31.
        var planningData = Map.of(
                "squat", new Signal(true, Direction.INCREASE, kg("5")),
                "bench", new Signal(false, Direction.INCREASE, kg("5")),
                "row", new Signal(true, Direction.DECREASE, kg("1.25"))
        );
        var limits = new Limits(Set.of("deadlift"), kg("2.5"));
        var result = new TrainingLoadCalculator().calculate(plan, planningData, limits);

        System.out.println("A32 — расчётная нагрузка");
        for (var item : result.recommendations()) {
            System.out.printf("%s: %s → %s кг. %s%n",
                    item.exercise().title(), format(item.exercise().currentKg()),
                    format(item.nextKg()), item.reason());
        }
        for (var exercise : result.excluded()) {
            System.out.printf("%s: исключено по ограничению клиента.%n", exercise.title());
        }
    }

    private static BigDecimal kg(String value) {
        return new BigDecimal(value);
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}

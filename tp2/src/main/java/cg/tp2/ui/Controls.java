package cg.tp2.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.SpinnerValueFactory.DoubleSpinnerValueFactory;
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory;

/**
 * Fábrica de controles com o comportamento padrão da aplicação.
 */
public final class Controls {

    private Controls() {
    }

    /**
     * Spinner numérico que pode ser ajustado só com o mouse: setas
     * (clique) e roda do mouse. Digitar continua possível, mas não é necessário.
     */
    public static Spinner<Double> doubleSpinner(double min, double max, double initial, double step) {
        Spinner<Double> spinner = new Spinner<>(new DoubleSpinnerValueFactory(min, max, initial, step));
        configure(spinner);
        return spinner;
    }

    private static <T> void configure(Spinner<T> spinner) {
        spinner.setEditable(true);
        spinner.setMaxWidth(Double.MAX_VALUE);
        spinner.setOnScroll(event -> {
            if (event.getDeltaY() > 0) {
                spinner.increment();
            } else if (event.getDeltaY() < 0) {
                spinner.decrement();
            }
        });
        spinner.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                commitText(spinner);
            }
        });
        // Enter confirma o texto digitado
        spinner.getEditor().setOnAction(e -> commitText(spinner));
    }

    /** Versão inteira do {@link #doubleSpinner}. */
    public static Spinner<Integer> intSpinner(int min, int max, int initial, int step) {
        Spinner<Integer> spinner = new Spinner<>(new IntegerSpinnerValueFactory(min, max, initial, step));
        configure(spinner);
        return spinner;
    }

    /** Valor atual do spinner, considerando também um texto digitado e ainda não confirmado. */
    public static <T> T valueOf(Spinner<T> spinner) {
        commitText(spinner);
        return spinner.getValue();
    }

    /** Converte o texto digitado em valor; se for inválido, restaura o valor anterior. */
    private static <T> void commitText(Spinner<T> spinner) {
        SpinnerValueFactory<T> factory = spinner.getValueFactory();
        try {
            T typed = factory.getConverter().fromString(spinner.getEditor().getText());
            if (typed != null) {
                factory.setValue(typed); // a fábrica limita o valor ao intervalo [min, max]
            }
        } catch (RuntimeException invalidText) {
            // texto inválido: mantém o valor anterior
        }
        spinner.getEditor().setText(factory.getConverter().toString(factory.getValue()));
    }

    public static void info(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setTitle("Informação");
        alert.setHeaderText(header);
        alert.showAndWait();
    }

    public static void warn(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setTitle("Atenção");
        alert.setHeaderText(header);
        alert.showAndWait();
    }
}

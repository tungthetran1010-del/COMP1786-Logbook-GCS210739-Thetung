
package com.example.bmicalculator;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText edtWeight, edtHeight, edtFeet, edtInches;

    private TextView btnKg, btnLb;
    private TextView btnCm, btnM, btnFtIn;

    private TextView txtWeightError, txtHeightError;
    private TextView txtBMI, txtCategory, txtAdvice, txtMarker;

    private LinearLayout layoutResult, layoutFeetInches, header;

    private FrameLayout bmiBarContainer;

    private Button btnCalculate, btnReset;

    private View rootLayout;

    private String weightUnit = "kg";
    private String heightUnit = "cm";

    private boolean darkMode = false;

    private final int GREEN = Color.rgb(219, 39, 119);        // Hồng đậm (Rose Pink)
    private final int LIGHT_GREEN = Color.rgb(252, 231, 243); // Hồng phấn nhạt
    private final int RED = Color.rgb(225, 29, 72);           // Đỏ hồng báo lỗi

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupUnitButtons();
        setupActionButtons();
        updateUnitUI();

        findViewById(R.id.btnDarkMode).setOnClickListener(v -> {
            darkMode = !darkMode;
            updateTheme();
        });
    }

    private void initViews() {

        rootLayout = findViewById(R.id.rootLayout);
        header = findViewById(R.id.header);

        edtWeight = findViewById(R.id.edtWeight);
        edtHeight = findViewById(R.id.edtHeight);
        edtFeet = findViewById(R.id.edtFeet);
        edtInches = findViewById(R.id.edtInches);

        btnKg = findViewById(R.id.btnKg);
        btnLb = findViewById(R.id.btnLb);

        btnCm = findViewById(R.id.btnCm);
        btnM = findViewById(R.id.btnM);
        btnFtIn = findViewById(R.id.btnFtIn);

        txtWeightError = findViewById(R.id.txtWeightError);
        txtHeightError = findViewById(R.id.txtHeightError);

        txtBMI = findViewById(R.id.txtBMI);
        txtCategory = findViewById(R.id.txtCategory);
        txtAdvice = findViewById(R.id.txtAdvice);
        txtMarker = findViewById(R.id.txtMarker);

        layoutResult = findViewById(R.id.layoutResult);
        layoutFeetInches = findViewById(R.id.layoutFeetInches);

        bmiBarContainer = findViewById(R.id.bmiBarContainer);

        btnCalculate = findViewById(R.id.btnCalculate);
        btnReset = findViewById(R.id.btnReset);
    }

    // UNIT BUTTONS

    private void setupUnitButtons() {

        btnKg.setOnClickListener(v -> changeWeightUnit("kg"));
        btnLb.setOnClickListener(v -> changeWeightUnit("lb"));

        btnCm.setOnClickListener(v -> changeHeightUnit("cm"));
        btnM.setOnClickListener(v -> changeHeightUnit("m"));
        btnFtIn.setOnClickListener(v -> changeHeightUnit("ft-in"));
    }

    // CHANGE WEIGHT UNIT

    private void changeWeightUnit(String newUnit) {

        if (!weightUnit.equals(newUnit)) {

            String value = edtWeight.getText().toString().trim();

            if (!value.isEmpty()) {
                try {
                    double weight = Double.parseDouble(value.replace(",", "."));

                    if (weightUnit.equals("kg")) {
                        weight = weight * 2.20462262;
                    } else {
                        weight = weight / 2.20462262;
                    }

                    edtWeight.setText(
                            String.format(Locale.US, "%.1f", weight)
                    );

                } catch (NumberFormatException ignored) {
                    edtWeight.setText("");
                }
            }

            weightUnit = newUnit;
            clearResult();
            hideErrors();
            updateUnitUI();
        }
    }

    // CHANGE HEIGHT UNIT

    private void changeHeightUnit(String newUnit) {

        if (heightUnit.equals(newUnit)) {
            return;
        }

        double heightCm = 0;
        boolean hasValue = false;

        try {

            if (heightUnit.equals("cm")) {

                String value = edtHeight.getText().toString().trim();

                if (!value.isEmpty()) {
                    heightCm = Double.parseDouble(value.replace(",", "."));
                    hasValue = true;
                }

            } else if (heightUnit.equals("m")) {

                String value = edtHeight.getText().toString().trim();

                if (!value.isEmpty()) {
                    heightCm = Double.parseDouble(value.replace(",", ".")) * 100;
                    hasValue = true;
                }

            } else {

                String feetText = edtFeet.getText().toString().trim();
                String inchesText = edtInches.getText().toString().trim();

                if (!feetText.isEmpty() || !inchesText.isEmpty()) {

                    double feet = feetText.isEmpty() ? 0 :
                            Double.parseDouble(feetText);

                    double inches = inchesText.isEmpty() ? 0 :
                            Double.parseDouble(inchesText.replace(",", "."));

                    heightCm = (feet * 12 + inches) * 2.54;
                    hasValue = true;
                }
            }

        } catch (NumberFormatException ignored) {
            hasValue = false;
        }

        heightUnit = newUnit;

        edtHeight.setText("");
        edtFeet.setText("");
        edtInches.setText("");

        if (hasValue) {

            if (newUnit.equals("cm")) {

                edtHeight.setText(
                        String.format(Locale.US, "%.1f", heightCm)
                );

            } else if (newUnit.equals("m")) {

                edtHeight.setText(
                        String.format(Locale.US, "%.2f", heightCm / 100)
                );

            } else {

                double totalInches = heightCm / 2.54;
                int feet = (int) (totalInches / 12);
                double inches = totalInches - feet * 12;

                edtFeet.setText(String.valueOf(feet));
                edtInches.setText(
                        String.format(Locale.US, "%.1f", inches)
                );
            }
        }

        clearResult();
        hideErrors();
        updateUnitUI();
    }

    // UPDATE UNIT INTERFACE

    private void updateUnitUI() {

        setUnitStyle(btnKg, weightUnit.equals("kg"));
        setUnitStyle(btnLb, weightUnit.equals("lb"));

        setUnitStyle(btnCm, heightUnit.equals("cm"));
        setUnitStyle(btnM, heightUnit.equals("m"));
        setUnitStyle(btnFtIn, heightUnit.equals("ft-in"));

        edtWeight.setHint(
                weightUnit.equals("kg")
                        ? "Enter your weight (kg)"
                        : "Enter your weight (lb)"
        );

        if (heightUnit.equals("cm")) {

            edtHeight.setVisibility(View.VISIBLE);
            layoutFeetInches.setVisibility(View.GONE);
            edtHeight.setHint("Enter your height (cm)");

        } else if (heightUnit.equals("m")) {

            edtHeight.setVisibility(View.VISIBLE);
            layoutFeetInches.setVisibility(View.GONE);
            edtHeight.setHint("Enter your height (m)");

        } else {

            edtHeight.setVisibility(View.GONE);
            layoutFeetInches.setVisibility(View.VISIBLE);
        }
    }

    private void setUnitStyle(TextView view, boolean selected) {

        view.setBackgroundColor(
                selected ? LIGHT_GREEN :
                        (darkMode ? Color.rgb(35, 45, 43) : Color.WHITE)
        );

        view.setTextColor(
                selected ? GREEN :
                        (darkMode ? Color.WHITE : Color.DKGRAY)
        );

        view.setTypeface(
                null,
                selected ? android.graphics.Typeface.BOLD :
                        android.graphics.Typeface.NORMAL
        );
    }

    // CALCULATE BUTTON

    private void setupActionButtons() {

        btnCalculate.setOnClickListener(v -> calculateBMI());

        btnReset.setOnClickListener(v -> resetForm());
    }

    // CALCULATE BMI

    private void calculateBMI() {

        hideErrors();
        clearResult();

        boolean valid = true;

        double weight = 0;
        double height = 0;

        // WEIGHT VALIDATION

        String weightText = edtWeight.getText().toString().trim();

        if (weightText.isEmpty()) {

            showWeightError("This field is required");
            valid = false;

        } else {

            try {

                weight = Double.parseDouble(weightText.replace(",", "."));

                if (weightUnit.equals("lb")) {
                    weight = weight / 2.20462262;
                }

                if (weight < 20 || weight > 300) {
                    showWeightError(
                            "Weight must be between " +
                                    (weightUnit.equals("kg")
                                            ? "20 and 300 kg"
                                            : "44.1 and 661.4 lb")
                    );
                    valid = false;
                }

            } catch (NumberFormatException e) {

                showWeightError("Please enter a valid weight");
                valid = false;
            }
        }

        // HEIGHT VALIDATION

        try {

            if (heightUnit.equals("cm")) {

                String value = edtHeight.getText().toString().trim();

                if (value.isEmpty()) {
                    showHeightError("This field is required");
                    valid = false;
                } else {
                    height = Double.parseDouble(value.replace(",", ".")) / 100;
                }

            } else if (heightUnit.equals("m")) {

                String value = edtHeight.getText().toString().trim();

                if (value.isEmpty()) {
                    showHeightError("This field is required");
                    valid = false;
                } else {
                    height = Double.parseDouble(value.replace(",", "."));
                }

            } else {

                String feetText = edtFeet.getText().toString().trim();
                String inchesText = edtInches.getText().toString().trim();

                if (feetText.isEmpty() && inchesText.isEmpty()) {

                    showHeightError("Please enter your feet and inches");
                    valid = false;

                } else {

                    double feet = feetText.isEmpty() ? 0 :
                            Double.parseDouble(feetText);

                    double inches = inchesText.isEmpty() ? 0 :
                            Double.parseDouble(inchesText.replace(",", "."));

                    if (feet < 0 || inches < 0 || inches >= 12) {
                        showHeightError(
                                "Feet must be non-negative and inches must be from 0 to less than 12"
                        );
                        valid = false;
                    } else {
                        height = (feet * 12 + inches) * 0.0254;
                    }
                }
            }

            if (valid && (height < 0.5 || height > 2.5)) {

                showHeightError(
                        "Height must be between 50 and 250 cm"
                );

                valid = false;
            }

        } catch (NumberFormatException e) {

            showHeightError("Please enter a valid height");
            valid = false;
        }

        if (!valid) {
            return;
        }

        // BMI FORMULA

        double bmi = weight / (height * height);

        showResult(bmi);
    }

    // DISPLAY RESULT

    private void showResult(double bmi) {

        String category;
        String advice;
        int color;

        if (bmi < 18.5) {

            category = "UNDERWEIGHT";
            advice = "You are below the healthy range. Try to eat more balanced, nutritious meals.";
            color = Color.rgb(33, 150, 243);

        } else if (bmi < 25) {

            category = "NORMAL WEIGHT";
            advice = "Great! Your weight is in the healthy range. Keep up your healthy habits.";
            color = Color.rgb(56, 142, 60);

        } else if (bmi < 30) {

            category = "OVERWEIGHT";
            advice = "You are a bit above the healthy range. Regular exercise and a balanced diet can help.";
            color = Color.rgb(230, 81, 0);

        } else {

            category = "OBESE";
            advice = "Your BMI is in the obese range. It is a good idea to talk to a doctor for advice.";
            color = Color.rgb(198, 40, 40);
        }

        txtBMI.setText(String.format(Locale.US, "%.1f", bmi));

        txtBMI.setTextColor(color);
        txtCategory.setText(category);
        txtCategory.setTextColor(color);

        txtAdvice.setText(advice);

        layoutResult.setVisibility(View.VISIBLE);

        // Move BMI marker on the bar (display range 10 - 40)
        bmiBarContainer.post(() -> {

            float fraction = (float) ((bmi - 10) / 30.0);
            fraction = Math.max(0f, Math.min(1f, fraction));

            int barWidth = bmiBarContainer.getWidth();

            txtMarker.setTranslationX(
                    fraction * barWidth - txtMarker.getWidth() / 2f
            );

            txtMarker.setTextColor(color);
        });
    }

    // ERROR MESSAGES

    private void showWeightError(String message) {

        txtWeightError.setText(message);
        txtWeightError.setVisibility(View.VISIBLE);

        edtWeight.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(RED)
        );
    }

    private void showHeightError(String message) {

        txtHeightError.setText(message);
        txtHeightError.setVisibility(View.VISIBLE);

        if (heightUnit.equals("ft-in")) {

            edtFeet.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(RED)
            );

            edtInches.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(RED)
            );

        } else {

            edtHeight.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(RED)
            );
        }
    }

    private void hideErrors() {

        txtWeightError.setVisibility(View.GONE);
        txtHeightError.setVisibility(View.GONE);

        int inputColor = darkMode ? Color.LTGRAY : Color.GRAY;

        edtWeight.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(inputColor)
        );

        edtHeight.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(inputColor)
        );

        edtFeet.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(inputColor)
        );

        edtInches.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(inputColor)
        );
    }

    // CLEAR RESULT

    private void clearResult() {
        layoutResult.setVisibility(View.GONE);
    }

    // RESET

    private void resetForm() {

        edtWeight.setText("");
        edtHeight.setText("");
        edtFeet.setText("");
        edtInches.setText("");

        weightUnit = "kg";
        heightUnit = "cm";

        hideErrors();
        clearResult();

        updateUnitUI();

        edtWeight.requestFocus();
    }

    // DARK MODE

    private void updateTheme() {

        int background = darkMode
                ? Color.rgb(26, 16, 24)
                : Color.rgb(255, 245, 248);

        int card = darkMode
                ? Color.rgb(46, 28, 42)
                : Color.rgb(252, 231, 243);

        int textColor = darkMode ? Color.WHITE : Color.rgb(76, 5, 25);

        rootLayout.setBackgroundColor(background);
        header.setBackgroundColor(
                darkMode ? Color.rgb(131, 24, 67) : Color.rgb(236, 72, 153)
        );

        layoutResult.setBackgroundColor(card);

        btnCalculate.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        darkMode ? Color.rgb(244, 114, 182) : Color.rgb(236, 72, 153)
                )
        );

        btnReset.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        darkMode ? Color.rgb(46, 28, 42) : Color.WHITE
                )
        );

        btnReset.setTextColor(
                darkMode ? Color.WHITE : GREEN
        );

        edtWeight.setTextColor(textColor);
        edtHeight.setTextColor(textColor);
        edtFeet.setTextColor(textColor);
        edtInches.setTextColor(textColor);

        edtWeight.setHintTextColor(Color.GRAY);
        edtHeight.setHintTextColor(Color.GRAY);
        edtFeet.setHintTextColor(Color.GRAY);
        edtInches.setHintTextColor(Color.GRAY);

        txtAdvice.setTextColor(textColor);

        TextView darkButton = findViewById(R.id.btnDarkMode);
        darkButton.setText(darkMode ? "Light" : "Dark");

        updateUnitUI();
        hideErrors();
    }
}
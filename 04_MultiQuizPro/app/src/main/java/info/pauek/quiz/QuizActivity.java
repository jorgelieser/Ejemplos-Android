package info.pauek.quiz;

import android.content.DialogInterface;
import android.os.Bundle;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class QuizActivity extends AppCompatActivity {

    private static class VocabularyItem {
        String word;
        int iconRes;

        VocabularyItem(String word, int iconRes) {
            this.word = word;
            this.iconRes = iconRes;
        }
    }

    private enum ExerciseType {
        IMAGE_TO_WORD,
        SCRAMBLED_WORD,
        TRUE_FALSE
    }

    private static class Exercise {
        ExerciseType type;
        String prompt;
        int iconRes;
        String expected;
        String[] options;
        int correctIndex;

        Exercise(ExerciseType type, String prompt, int iconRes, String expected, String[] options, int correctIndex) {
            this.type = type;
            this.prompt = prompt;
            this.iconRes = iconRes;
            this.expected = expected;
            this.options = options;
            this.correctIndex = correctIndex;
        }
    }

    private final int[] answerIds = {R.id.answer1, R.id.answer2, R.id.answer3, R.id.answer4};
    private final int[] iconPool = {
            android.R.drawable.ic_menu_gallery,
            android.R.drawable.ic_menu_camera,
            android.R.drawable.ic_menu_compass,
            android.R.drawable.ic_menu_agenda,
            android.R.drawable.ic_menu_call,
            android.R.drawable.ic_menu_crop,
            android.R.drawable.ic_menu_directions,
            android.R.drawable.ic_menu_manage
    };

    private EditText inputWords;
    private Button btnGenerate;
    private Button btnNext;
    private Button btnPrev;
    private Button btnRestart;
    private TextView textProgress;
    private TextView textQuestion;
    private TextView textHint;
    private ImageView imageWord;
    private RadioGroup answerGroup;

    private List<VocabularyItem> vocabulary = new ArrayList<>();
    private List<Exercise> exercises = new ArrayList<>();

    private int currentExercise = 0;
    private int[] answers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        inputWords = (EditText) findViewById(R.id.input_words);
        btnGenerate = (Button) findViewById(R.id.btn_generate);
        btnNext = (Button) findViewById(R.id.btn_next);
        btnPrev = (Button) findViewById(R.id.btn_prev);
        btnRestart = (Button) findViewById(R.id.btn_restart);
        textProgress = (TextView) findViewById(R.id.text_progress);
        textQuestion = (TextView) findViewById(R.id.text_question);
        textHint = (TextView) findViewById(R.id.text_hint);
        imageWord = (ImageView) findViewById(R.id.image_word);
        answerGroup = (RadioGroup) findViewById(R.id.answer_group);

        inputWords.setText(getString(R.string.default_words));

        inputWords.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                btnGenerate.setEnabled(s.toString().trim().length() > 0);
            }
        });

        btnGenerate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                buildSession();
            }
        });

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAnswer();
                if (currentExercise < exercises.size() - 1) {
                    currentExercise++;
                    showExercise();
                } else {
                    showResults();
                }
            }
        });

        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAnswer();
                if (currentExercise > 0) {
                    currentExercise--;
                    showExercise();
                }
            }
        });

        btnRestart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                buildSession();
            }
        });

        buildSession();
    }

    private void buildSession() {
        vocabulary = parseVocabulary(inputWords.getText().toString());
        if (vocabulary.size() < 2) {
            showErrorDialog();
            return;
        }

        exercises = buildExercises(vocabulary);
        answers = new int[exercises.size()];
        for (int i = 0; i < answers.length; i++) {
            answers[i] = -1;
        }
        currentExercise = 0;
        showExercise();
    }

    private List<VocabularyItem> parseVocabulary(String raw) {
        List<VocabularyItem> result = new ArrayList<>();
        String[] tokens = raw.split(",");
        int iconIndex = 0;
        for (String token : tokens) {
            String clean = token.trim();
            if (clean.length() > 0) {
                result.add(new VocabularyItem(clean, iconPool[iconIndex % iconPool.length]));
                iconIndex++;
            }
        }
        return result;
    }

    private List<Exercise> buildExercises(List<VocabularyItem> words) {
        List<Exercise> result = new ArrayList<>();

        for (VocabularyItem word : words) {
            String[] options = buildOptions(words, word.word);
            int correctIndex = indexOf(options, word.word);
            result.add(new Exercise(
                    ExerciseType.IMAGE_TO_WORD,
                    getString(R.string.exercise_image_to_word),
                    word.iconRes,
                    word.word,
                    options,
                    correctIndex));

            String scrambled = shuffleWord(word.word);
            String[] spellingOptions = buildSpellingOptions(word.word, words);
            result.add(new Exercise(
                    ExerciseType.SCRAMBLED_WORD,
                    getString(R.string.exercise_scrambled, scrambled),
                    word.iconRes,
                    word.word,
                    spellingOptions,
                    indexOf(spellingOptions, word.word)));

            VocabularyItem maybeWrong = words.get((words.indexOf(word) + 1) % words.size());
            boolean isTrue = words.indexOf(word) % 2 == 0;
            String candidate = isTrue ? word.word : maybeWrong.word;
            String[] tfOptions = {getString(R.string.true_word), getString(R.string.false_word), "", ""};
            result.add(new Exercise(
                    ExerciseType.TRUE_FALSE,
                    getString(R.string.exercise_true_false, candidate),
                    word.iconRes,
                    isTrue ? getString(R.string.true_word) : getString(R.string.false_word),
                    tfOptions,
                    isTrue ? 0 : 1));
        }

        Collections.shuffle(result, new Random());
        return result;
    }

    private String[] buildOptions(List<VocabularyItem> words, String correctWord) {
        List<String> pool = new ArrayList<>();
        for (VocabularyItem item : words) {
            pool.add(item.word);
        }
        Collections.shuffle(pool, new Random());

        List<String> options = new ArrayList<>();
        options.add(correctWord);
        for (String candidate : pool) {
            if (!candidate.equalsIgnoreCase(correctWord) && options.size() < 4) {
                options.add(candidate);
            }
        }
        while (options.size() < 4) {
            options.add(correctWord);
        }
        Collections.shuffle(options, new Random());
        return options.toArray(new String[4]);
    }

    private String[] buildSpellingOptions(String correctWord, List<VocabularyItem> words) {
        String[] options = buildOptions(words, correctWord);
        options[0] = correctWord;
        List<String> shuffled = new ArrayList<>();
        for (String option : options) {
            shuffled.add(option);
        }
        Collections.shuffle(shuffled, new Random());
        return shuffled.toArray(new String[4]);
    }

    private int indexOf(String[] options, String expected) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(expected)) {
                return i;
            }
        }
        return 0;
    }

    private String shuffleWord(String word) {
        List<Character> chars = new ArrayList<>();
        for (char c : word.toCharArray()) {
            chars.add(c);
        }
        Collections.shuffle(chars, new Random());
        StringBuilder sb = new StringBuilder();
        for (Character c : chars) {
            sb.append(c);
        }
        String shuffled = sb.toString();
        if (shuffled.equalsIgnoreCase(word) && word.length() > 1) {
            return word.substring(1) + word.charAt(0);
        }
        return shuffled;
    }

    private void saveAnswer() {
        int checkedId = answerGroup.getCheckedRadioButtonId();
        int selected = -1;
        for (int i = 0; i < answerIds.length; i++) {
            if (answerIds[i] == checkedId) {
                selected = i;
                break;
            }
        }
        answers[currentExercise] = selected;
    }

    private void showExercise() {
        Exercise exercise = exercises.get(currentExercise);

        textProgress.setText(getString(R.string.progress, currentExercise + 1, exercises.size()));
        textQuestion.setText(exercise.prompt);
        imageWord.setImageResource(exercise.iconRes);

        if (exercise.type == ExerciseType.IMAGE_TO_WORD) {
            textHint.setText(getString(R.string.hint_image));
        } else if (exercise.type == ExerciseType.SCRAMBLED_WORD) {
            textHint.setText(getString(R.string.hint_scrambled));
        } else {
            textHint.setText(getString(R.string.hint_true_false));
        }

        answerGroup.clearCheck();
        for (int i = 0; i < answerIds.length; i++) {
            RadioButton rb = (RadioButton) findViewById(answerIds[i]);
            String option = exercise.options[i];
            if (option == null || option.length() == 0) {
                rb.setVisibility(View.GONE);
                rb.setText("");
            } else {
                rb.setVisibility(View.VISIBLE);
                rb.setText(capitalize(option));
            }
            if (answers[currentExercise] == i) {
                rb.setChecked(true);
            }
        }

        btnPrev.setVisibility(currentExercise == 0 ? View.GONE : View.VISIBLE);
        btnNext.setText(currentExercise == exercises.size() - 1 ? R.string.finish : R.string.next);
    }

    private String capitalize(String input) {
        if (input.length() == 0) {
            return input;
        }
        return input.substring(0, 1).toUpperCase(Locale.US) + input.substring(1);
    }

    private void showResults() {
        int correct = 0;
        int wrong = 0;
        int empty = 0;

        for (int i = 0; i < exercises.size(); i++) {
            if (answers[i] == -1) {
                empty++;
            } else if (answers[i] == exercises.get(i).correctIndex) {
                correct++;
            } else {
                wrong++;
            }
        }

        String message = getString(R.string.results_message, correct, wrong, empty);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.results)
                .setMessage(message)
                .setCancelable(false)
                .setNegativeButton(R.string.start_over, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        buildSession();
                    }
                })
                .setPositiveButton(R.string.finish, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .create()
                .show();
    }

    private void showErrorDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.input_error_title)
                .setMessage(R.string.input_error_body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}

package com.kathacut.editor;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import android.app.Activity;
import android.app.AlertDialog;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

public class MainActivity extends Activity {
    private View libraryView;
    private View editorView;
    private ListView documentList;
    private TextView emptyView;
    private TextView documentTitle;
    private EditText editor;
    private File currentFile;
    private File documentsDirectory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        libraryView = findViewById(R.id.libraryView);
        editorView = findViewById(R.id.editorView);
        documentList = findViewById(R.id.documentList);
        emptyView = findViewById(R.id.emptyView);
        documentTitle = findViewById(R.id.documentTitle);
        editor = findViewById(R.id.editor);
        documentsDirectory = new File(getFilesDir(), "documents");
        if (!documentsDirectory.exists()) {
            documentsDirectory.mkdirs();
        }

        findViewById(R.id.newDocumentButton).setOnClickListener(v -> showNewDocumentDialog());
        findViewById(R.id.backButton).setOnClickListener(v -> showLibrary());
        findViewById(R.id.saveButton).setOnClickListener(v -> saveCurrentDocument());
        findViewById(R.id.boldButton).setOnClickListener(v -> toggleSelectedStyle(Typeface.BOLD));
        findViewById(R.id.italicButton).setOnClickListener(v -> toggleSelectedStyle(Typeface.ITALIC));
        findViewById(R.id.listButton).setOnClickListener(v -> applyMarkdownPrefix("• "));
        findViewById(R.id.markdownButton).setOnClickListener(v -> applyMarkdownPrefix("# "));
        findViewById(R.id.plainButton).setOnClickListener(v -> {
            Toast.makeText(this, "Create a document ending in .txt for plain text",
                Toast.LENGTH_SHORT).show();
        });

        documentList.setOnItemClickListener((parent, view, position, id) -> openDocument((File) parent.getItemAtPosition(position)));
        refreshLibrary();
    }

    private void showNewDocumentDialog() {
        EditText nameInput = new EditText(this);
        nameInput.setHint("Document name");

        new AlertDialog.Builder(this)
            .setTitle("New document")
            .setView(nameInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {
                String name = nameInput.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, "Enter a name", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!name.endsWith(".md") && !name.endsWith(".txt")) {
                    name += ".md";
                }
                openDocument(new File(documentsDirectory, name));
            })
            .show();
    }

    private void openDocument(File file) {
        currentFile = file;
        String content = "";
        if (file.exists()) {
            content = readFile(file);
        } else {
            try {
                file.createNewFile();
            } catch (Exception ignored) {
            }
        }
        documentTitle.setText(file.getName());
        editor.setText(content);
        editor.setSelection(editor.getText().length());
        libraryView.setVisibility(View.GONE);
        editorView.setVisibility(View.VISIBLE);
    }

    private void saveCurrentDocument() {
        if (currentFile == null) {
            showLibrary();
            return;
        }
        try (FileWriter writer = new FileWriter(currentFile, false)) {
            writer.write(editor.getText().toString());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            refreshLibrary();
        } catch (Exception exception) {
            Toast.makeText(this, "Could not save document", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLibrary() {
        if (editorView.getVisibility() == View.VISIBLE) {
            saveCurrentDocument();
        }
        editorView.setVisibility(View.GONE);
        libraryView.setVisibility(View.VISIBLE);
        refreshLibrary();
    }

    private void refreshLibrary() {
        File[] files = documentsDirectory.listFiles((dir, name) ->
            name.toLowerCase(Locale.ROOT).endsWith(".txt")
                || name.toLowerCase(Locale.ROOT).endsWith(".md"));
        ArrayList<File> documents = new ArrayList<>();
        if (files != null) {
            Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
            documents.addAll(Arrays.asList(files));
        }
        ArrayAdapter<File> adapter = new ArrayAdapter<File>(this,
            android.R.layout.simple_list_item_1, documents) {
            @Override
            public android.view.View getView(int position, android.view.View convertView,
                                             android.view.ViewGroup parent) {
                TextView textView = (TextView) super.getView(position, convertView, parent);
                File file = getItem(position);
                textView.setText(file == null ? "" : file.getName());
                textView.setTextColor(getResources().getColor(R.color.ink));
                textView.setTextSize(16);
                textView.setPadding(32, 24, 32, 24);
                textView.setBackgroundResource(android.R.drawable.dialog_holo_light_frame);
                return textView;
            }
        };
        documentList.setAdapter(adapter);
        emptyView.setVisibility(documents.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String readFile(File file) {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (result.length() > 0) {
                    result.append('\n');
                }
                result.append(line);
            }
        } catch (Exception ignored) {
        }
        return result.toString();
    }

    private void toggleSelectedStyle(int style) {
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start == end) {
            Toast.makeText(this, "Select text to format", Toast.LENGTH_SHORT).show();
            return;
        }
        Editable text = editor.getText();
        String marker = style == Typeface.BOLD ? "**" : "*";
        int markerLength = marker.length();
        boolean hasStyle = start >= markerLength && end + markerLength <= text.length()
            && text.subSequence(start - markerLength, start).toString().equals(marker)
            && text.subSequence(end, end + markerLength).toString().equals(marker);
        if (hasStyle) {
            text.delete(end, end + markerLength);
            text.delete(start - markerLength, start);
            editor.setSelection(start - markerLength, end - markerLength);
        } else {
            text.insert(end, marker);
            text.insert(start, marker);
            editor.setSelection(start + markerLength, end + markerLength);
        }
    }

    private void applyMarkdownPrefix(String prefix) {
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start < 0) {
            start = 0;
        }
        if (end < start) {
            end = start;
        }
        if (prefix.isEmpty()) {
            Toast.makeText(this, "Markdown formatting is available by editing # and * markers",
                Toast.LENGTH_SHORT).show();
            return;
        }
        editor.getText().replace(start, end, prefix + editor.getText().subSequence(start, end));
        editor.setSelection(start + prefix.length());
    }

    @Override
    public void onBackPressed() {
        if (editorView.getVisibility() == View.VISIBLE) {
            showLibrary();
        } else {
            super.onBackPressed();
        }
    }
}

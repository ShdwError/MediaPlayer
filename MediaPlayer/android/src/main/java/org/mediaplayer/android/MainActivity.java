package org.mediaplayer.android;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.io.IOException;
import java.nio.file.Path;
import Tools.Core.Files.Data.Exceptions.DataTypeException;

public class MainActivity extends AppCompatActivity {

    private MediaPlayerViewModel viewModel;
    private AndroidUI ui;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            Path path = Path.of("MediaPlayer").toAbsolutePath();
            this.viewModel = new ViewModelProvider(this).get(MediaPlayerViewModel.class);
            boolean notCreated = viewModel.audio == null;
            if(notCreated) {
                viewModel.fileLogic = new AndroidFileLogic(this, path);
                viewModel.audio = new AndroidAudio(this, path);

                viewModel.fileLogic.create(viewModel.audio);
            }
            this.ui = new AndroidUI(this);

            viewModel.audio.create(viewModel.fileLogic, ui);
            this.ui.create(viewModel.audio, viewModel.fileLogic);
        } catch (IOException | DataTypeException e) {
            throw new RuntimeException(e);
        }
        Log.println(Log.ASSERT, "Test", "Finish");

        this.ui.start();
    }
    public void save(){
        try {
            viewModel.fileLogic.save();
        }
        catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        save();
    }
    @Override
    protected void onPause() {
        super.onPause();
        save();
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();

        if(isFinishing())
            viewModel.audio.closePlayer();
    }
}

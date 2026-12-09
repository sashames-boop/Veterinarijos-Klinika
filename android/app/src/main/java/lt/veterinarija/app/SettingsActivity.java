package lt.veterinarija.app;
import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.ui.Ui;

public class SettingsActivity extends BaseActivity {
    @Override protected boolean requiresLogin(){return false;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);screen(getString(R.string.server_address),null);
        LinearLayout form=ui.column();
        ui.label(form,getString(R.string.server_instructions));
        EditText address=ui.textField(form,"server",getString(R.string.api_address));address.setText(session.getBaseUrl());
        ui.label(form,getString(R.string.server_change_notice));
        ui.button(form,getString(R.string.save),()->{session.setBaseUrl(Ui.required(address,getString(R.string.server_address_required)));login();});
        body(ui.scroll(form));
    }
}

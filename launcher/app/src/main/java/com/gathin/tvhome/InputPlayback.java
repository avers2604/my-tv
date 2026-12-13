package com.gathin.tvhome;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;

/** Uses the same TV inputs from Home, its remote shortcut and Quick Control. */
final class InputPlayback {
    private final Context context;
    private final Config config;

    InputPlayback(Context context, Config config) {
        this.context = context;
        this.config = config;
    }

    boolean openTricolor(String port, String cecMode) {
        if (TricolorInput.find(context, config.inputSources, port) == null) return false;
        if (!TricolorInput.CEC_USE_PORT.equals(cecMode)) {
            TvInputInfo receiver = TricolorInput.selectedCecDevice(cecMode, TricolorInput.cecDevices(context, port));
            if (receiver != null && open(receiver.getId())) return true;
        }
        return open(port);
    }

    /** Switches to a passthrough input (HDMI, AV). An input mapped in `input_sources` is opened by sending
     *  `input_action` with its source number as the int extra "input" (Xiaomi China firmware, whose tvplayer
     *  answers com.xiaomi.mitv.tvplayer.EXTSRC_PLAY and nothing else). Otherwise the standard way is
     *  ACTION_VIEW on its channel URI, which the Live TV app handles; where nothing takes that, the
     *  configured `input_action` is sent with the same URI instead (XGIMI's HDMI player only answers
     *  com.xgimi.action.hdmiPlayer). An `input_action` written as "package/.Activity" starts that activity
     *  itself, ahead of the standard way, for firmware that answers the channel URI with "unsupported"
     *  (Redmi X65, MiTV-NSOP0: com.xiaomi.mitv.tvplayer/.ExternalSourceActivity). With `input_uri_scheme` set (YaOS: live-tv) the same URI goes out
     *  with that scheme and no MIME type. A player guarded by a permission this build does not declare
     *  throws SecurityException, which used to take Home down with it (YaOS before the manifest asked
     *  for ACCESS_TV_SOURCE). */
    boolean open(String inputId) {
        // A CEC device is a child input of its HDMI port; the vendor source number belongs to the port
        // (MiTV-MFFU0). Only that lookup uses the parent: the generic path below still opens the child.
        String sourceId = inputId;
        TvInputManager tim = context.getSystemService(TvInputManager.class);
        if (tim != null) {
            try {
                TvInputInfo info = tim.getTvInputInfo(inputId);
                if (info != null && info.getParentId() != null) sourceId = info.getParentId();
            } catch (RuntimeException ignored) {
            }
        }
        Integer source = InputSources.mapped(config.inputSources, sourceId);
        if (source != null && source >= 0 && !config.inputAction.isEmpty()) {
            try {
                context.startActivity(inputActionIntent().putExtra("input", source.intValue())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (ActivityNotFoundException | SecurityException e) {
                // fall through to the standard way
            }
        } else if (source == null && InputSources.isComponent(config.inputAction)) {
            // An activity named in input_action is the vendor's own source picker (Xiaomi: tvplayer's
            // ExternalSourceActivity). Its firmware answers the standard channel URI with "unsupported", so the
            // row goes straight there; the picker is the overlay the remote's Source button opens.
            try {
                context.startActivity(inputActionIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (ActivityNotFoundException | SecurityException e) {
                // fall through to the standard way
            }
        }
        Uri uri = TvContract.buildChannelUriForPassthroughInput(inputId);
        Intent view = (config.inputUriScheme.isEmpty()
                ? new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "vnd.android.cursor.item/channel")
                : new Intent(Intent.ACTION_VIEW, uri.buildUpon().scheme(config.inputUriScheme).build()))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // The configured TV player takes precedence. Several TCL firmwares expose inputs from
        // com.tcl.tvinput or com.tcl.tvpassthrough, with the player in com.tcl.tv.
        if (!config.liveTvPackage.isEmpty() && tryStartInput(new Intent(view).setPackage(config.liveTvPackage))) return true;
        if (inputId.startsWith("com.tcl.") && !"com.tcl.tv".equals(config.liveTvPackage)
                && tryStartInput(new Intent(view).setPackage("com.tcl.tv"))) return true;
        // A generic channel URI can be claimed by an unrelated app, so try it after the TV players.
        if (tryStartInput(view)) return true;
        return !config.inputAction.isEmpty() && tryStartInput(inputActionIntent()
                .setDataAndType(uri, "vnd.android.cursor.item/channel").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private boolean tryStartInput(Intent intent) {
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    /** `input_action` as an intent: an explicit component when it reads "package/.Activity", else an action. */
    private Intent inputActionIntent() {
        ComponentName component = InputSources.isComponent(config.inputAction)
                ? ComponentName.unflattenFromString(config.inputAction) : null;
        return component != null ? new Intent().setComponent(component) : new Intent(config.inputAction);
    }

}

package io.github.avers2604.mytv.connect;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** System-bound shortcut only: no TV connection or command execution in the TileService. */
public final class RemoteTileService extends TileService {
    @Override public void onStartListening(){super.onStartListening();render();}
    @Override public void onTileAdded(){super.onTileAdded();render();}
    private void render(){
        Tile tile=getQsTile();
        if(tile==null)return;
        RemoteWidgetTarget target=new RemoteTileStore(this).selected();
        tile.setLabel(getString(R.string.tile_title));
        // INACTIVE means a launcher shortcut, not a reported TV power/connection state.
        tile.setState(Tile.STATE_INACTIVE);
        if(Build.VERSION.SDK_INT>=29)
            tile.setSubtitle(target==null?getString(R.string.tile_choose):new NativeTvProfiles(this).label(target.address,target.pin));
        tile.setContentDescription(getString(R.string.tile_title));
        tile.updateTile();
    }
    @Override public void onClick(){
        super.onClick();
        if(isLocked())unlockAndRun(()->{if(!isLocked())open();});
        else open();
    }
    // The Intent overload is required below API 34; the PendingIntent overload is unavailable there.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @SuppressWarnings("deprecation")
    private void open(){
        Intent intent=new Intent(this,RemoteTileActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if(Build.VERSION.SDK_INT>=34){
            PendingIntent launch=PendingIntent.getActivity(this,0,intent,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            startActivityAndCollapse(launch);
        }else startActivityAndCollapse(intent);
    }
}

package com.example.mockgpsfav;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_CHOOSER_REQ = 2001;
    private static final int PERM_REQ = 2002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestNeededPermissions();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);

        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                Intent intent = params.createIntent();
                try {
                    startActivityForResult(intent, FILE_CHOOSER_REQ);
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.loadDataWithBaseURL(null, buildHtml(), "text/html", "UTF-8", null);
    }

    private void requestNeededPermissions() {
        String[] perms = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.POST_NOTIFICATIONS
                }
                : new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                };

        boolean needAsk = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                needAsk = true;
                break;
            }
        }
        if (needAsk) {
            ActivityCompat.requestPermissions(this, perms, PERM_REQ);
        }
    }

    public class Bridge {
        @JavascriptInterface
        public void startMock(double lat, double lng, String name) {
            Intent i = new Intent(MainActivity.this, MockLocationService.class);
            i.putExtra(MockLocationService.EXTRA_LAT, lat);
            i.putExtra(MockLocationService.EXTRA_LNG, lng);
            i.putExtra(MockLocationService.EXTRA_NAME, name);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        }

        @JavascriptInterface
        public void stopMock() {
            Intent i = new Intent(MainActivity.this, MockLocationService.class);
            stopService(i);
        }

        @JavascriptInterface
        public void openDevOptions() {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQ) {
            if (filePathCallback == null) return;
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    private String buildHtml() {
        return "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='UTF-8'/>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'/>" +
                "<style>" +
                "body{font-family:Arial,sans-serif;margin:0;padding:8px;background:#e5e7eb;color:#111827;}" +
                ".panel{background:#fff;border:1px solid #cbd5e1;border-radius:6px;padding:8px;margin-bottom:8px;}" +
                ".row{display:flex;gap:6px;margin-bottom:6px;flex-wrap:wrap;align-items:center;}" +
                ".row:last-child{margin-bottom:0;}" +
                "input,select{flex:1;min-width:95px;padding:7px;border:1px solid #94a3b8;border-radius:5px;font-size:13px;}" +
                "button{padding:7px 10px;border:none;border-radius:5px;font-size:12px;font-weight:bold;background:#2563eb;color:#fff;}" +
                ".g{background:#16a34a;}.gy{background:#475569;}.r{background:#dc2626;}.o{background:#ea580c;}" +
                ".msg{background:#eff6ff;color:#1e3a8a;padding:6px 8px;border-radius:5px;font-size:12px;margin-top:6px;word-break:break-word;}" +
                ".fav-window{background:#fff;border:1px solid #94a3b8;border-radius:4px;overflow:hidden;}" +
                ".fav-header{background:#f8fafc;border-bottom:2px solid #0284c7;padding:8px 10px;font-size:16px;font-weight:bold;color:#0284c7;display:flex;justify-content:space-between;}" +
                ".fav-row{padding:9px 10px;border-bottom:1px solid #e2e8f0;}" +
                ".fav-name{font-size:15px;color:#334155;font-weight:600;margin-bottom:2px;}" +
                ".fav-coords{font-size:13px;color:#d946ef;direction:ltr;text-align:left;font-family:monospace;}" +
                ".fav-actions{margin-top:6px;display:flex;gap:6px;}" +
                "</style></head><body>" +
                "<div class='panel'><div class='row'>" +
                "<input id='latIn' type='text' value='27.729149'/>" +
                "<input id='lngIn' type='text' value='30.8316'/>" +
                "<button class='g' onclick='triggerMock(\"الموقع اليدوي\")'>تشغيل البث</button>" +
                "<button class='r' onclick='stopMockNow()'>إيقاف</button>" +
                "</div><div class='row'>" +
                "<input id='placeIn' type='text' placeholder='اسم المكان أو الأكونت'/>" +
                "<select id='addGrpSel'></select>" +
                "<input id='newGrpIn' type='text' placeholder='مجموعة جديدة'/>" +
                "</div><div class='row'>" +
                "<button class='g' onclick='addFav()'>+ حفظ</button>" +
                "<button class='gy' onclick='openDev()'>Developer Options</button>" +
                "</div><div id='st' class='msg'>جاهز. اضغط على أي اسم لبدء البث الوهمي فوراً.</div></div>" +
                "<div class='panel'><div class='row'>" +
                "<select id='filterGrpSel' onchange='onFilterGroupChange()' style='font-weight:bold;'></select>" +
                "<button class='gy' onclick='renameCurGroup()'>تعديل المجموعة</button>" +
                "<button class='r' onclick='deleteCurGroup()'>حذف المجموعة</button>" +
                "</div><div class='row'>" +
                "<input id='srchIn' type='text' placeholder='بحث في Favorites...' oninput='drawList()'/>" +
                "<button class='gy' onclick='sortItems()'>أبجدي</button>" +
                "<button id='cleanBtn' class='gy' onclick='toggleClean()'>إخفاء ###: مفعل</button>" +
                "</div><div class='row'>" +
                "<button class='g' onclick='openFileChooser()'>استيراد JSON</button>" +
                "<button class='o' onclick='exportNow()'>تصدير JSON</button>" +
                "<input id='filePick' type='file' onchange='onFileSelected(event)' style='display:none;'/>" +
                "</div></div>" +
                "<div class='fav-window'><div class='fav-header'><span id='favTitle'>Favorites</span><span id='cntBadge'>0</span></div><div id='listArea'></div></div>" +
                "<script>" +
                "var STORE_KEY='mock_gps_fav_v1',curGrp='ALL',hideJunk=true;" +
                "var db={groups:['ملاوي','دير مواس'],items:[{name:'مستشفي ملوي العام',group:'ملاوي',lat:27.729149,lng:30.8316}]};" +
                "try{var s=localStorage.getItem(STORE_KEY);if(s){var p=JSON.parse(s);if(p&&p.groups&&p.items)db=p;}}catch(e){}" +
                "function saveAll(){try{localStorage.setItem(STORE_KEY,JSON.stringify(db));}catch(e){}}" +
                "function setSt(t){document.getElementById('st').innerHTML=t;}" +
                "function num(v){if(typeof v==='number')return isNaN(v)?NaN:v;var m=String(v||'').match(/-?\\d+(?:\\.\\d+)?/);return m?parseFloat(m[0]):NaN;}" +
                "function openDev(){if(window.AndroidBridge)AndroidBridge.openDevOptions();}" +
                "function stopMockNow(){if(window.AndroidBridge)AndroidBridge.stopMock();setSt('تم إيقاف بث الموقع الوهمي.');}" +
                "function triggerMock(name){var la=num(document.getElementById('latIn').value),lo=num(document.getElementById('lngIn').value);if(isNaN(la)||isNaN(lo)){setSt('الإحداثيات غير صحيحة.');return;}if(window.AndroidBridge)AndroidBridge.startMock(la,lo,name||'موقع');setSt('جاري بث الموقع الوهمي ('+(name||'')+'): '+la+', '+lo);}" +
                "function selectAndMock(lat,lng,name){document.getElementById('latIn').value=lat;document.getElementById('lngIn').value=lng;triggerMock(name);}" +
                "function ensureGroup(g){var n=String(g||'').trim();if(!n)n='عام';if(db.groups.indexOf(n)===-1)db.groups.push(n);return n;}" +
                "function addFav(){var la=num(document.getElementById('latIn').value),lo=num(document.getElementById('lngIn').value);if(isNaN(la)||isNaN(lo)){setSt('الإحداثيات غير صحيحة.');return;}var typed=document.getElementById('newGrpIn').value.trim();var sel=document.getElementById('addGrpSel').value;var grp=ensureGroup(typed||sel||'عام');var title=document.getElementById('placeIn').value.trim()||('مكان '+(db.items.length+1));db.items.push({name:title,group:grp,lat:la,lng:lo});document.getElementById('placeIn').value='';document.getElementById('newGrpIn').value='';curGrp=grp;saveAll();refreshGroupDropdowns();drawList();setSt('تم حفظ ('+title+') في ('+grp+').');}" +
                "function refreshGroupDropdowns(){var f=document.getElementById('filterGrpSel'),a=document.getElementById('addGrpSel');f.innerHTML='';a.innerHTML='';var ao=document.createElement('option');ao.value='ALL';ao.innerHTML='الكل ('+db.items.length+')';f.appendChild(ao);for(var i=0;i<db.groups.length;i++){var gn=db.groups[i],cnt=0;for(var j=0;j<db.items.length;j++)if(db.items[j].group===gn)cnt++;var o1=document.createElement('option');o1.value=gn;o1.innerHTML=gn+' ('+cnt+')';f.appendChild(o1);var o2=document.createElement('option');o2.value=gn;o2.innerHTML=gn;a.appendChild(o2);}if(curGrp!=='ALL'&&db.groups.indexOf(curGrp)===-1)curGrp='ALL';f.value=curGrp;if(curGrp!=='ALL')a.value=curGrp;document.getElementById('favTitle').innerHTML=curGrp==='ALL'?'Favorites - الكل':'Favorites - '+curGrp;}" +
                "function onFilterGroupChange(){curGrp=document.getElementById('filterGrpSel').value;refreshGroupDropdowns();drawList();}" +
                "function renameCurGroup(){if(curGrp==='ALL'){setSt('اختر مجموعة أولاً.');return;}var oldN=curGrp,newN=prompt('الاسم الجديد:',oldN);if(!newN||!newN.trim()||newN.trim()===oldN)return;newN=newN.trim();var ex=db.groups.indexOf(newN)!==-1;for(var i=0;i<db.items.length;i++)if(db.items[i].group===oldN)db.items[i].group=newN;var idx=db.groups.indexOf(oldN);if(idx!==-1){if(ex)db.groups.splice(idx,1);else db.groups[idx]=newN;}curGrp=newN;saveAll();refreshGroupDropdowns();drawList();}" +
                "function deleteCurGroup(){if(curGrp==='ALL'){setSt('اختر مجموعة أولاً.');return;}var tg=curGrp;if(!confirm('حذف مجموعة ('+tg+') وعناصرها؟'))return;db.items=db.items.filter(function(x){return x.group!==tg;});var idx=db.groups.indexOf(tg);if(idx!==-1)db.groups.splice(idx,1);curGrp='ALL';saveAll();refreshGroupDropdowns();drawList();}" +
                "function sortItems(){db.items.sort(function(a,b){return String(a.name).localeCompare(String(b.name),'ar');});saveAll();drawList();}" +
                "function toggleClean(){hideJunk=!hideJunk;document.getElementById('cleanBtn').innerHTML=hideJunk?'إخفاء ###: مفعل':'إخفاء ###: معطل';drawList();}" +
                "function isJunk(it){if(!hideJunk)return false;return String(it.name||'').indexOf('###')!==-1||(Number(it.lat)===0&&Number(it.lng)===0);}" +
                "function drawList(){var q=document.getElementById('srchIn').value.toLowerCase(),area=document.getElementById('listArea');area.innerHTML='';var shown=0;for(var i=0;i<db.items.length;i++){var it=db.items[i];if(isJunk(it))continue;var okG=(curGrp==='ALL'||it.group===curGrp);var okS=(!q||String(it.name).toLowerCase().indexOf(q)!==-1||(it.lat+','+it.lng).indexOf(q)!==-1);if(okG&&okS){shown++;(function(idx,item){var r=document.createElement('div');r.className='fav-row';var t=document.createElement('div');t.className='fav-name';t.innerHTML=item.name+' <span style=\"font-size:11px;color:#64748b;\">['+item.group+']</span>';var c=document.createElement('div');c.className='fav-coords';c.innerHTML=item.lat+', '+item.lng;t.onclick=function(){selectAndMock(item.lat,item.lng,item.name);};c.onclick=function(){selectAndMock(item.lat,item.lng,item.name);};var act=document.createElement('div');act.className='fav-actions';var bd=document.createElement('button');bd.className='r';bd.innerHTML='حذف';bd.onclick=function(e){e.stopPropagation();db.items.splice(idx,1);saveAll();refreshGroupDropdowns();drawList();};act.appendChild(bd);r.appendChild(t);r.appendChild(c);r.appendChild(act);area.appendChild(r);})(i,it);}}document.getElementById('cntBadge').innerHTML=shown;if(!shown)area.innerHTML='<div class=\"msg\">لا توجد عناصر.</div>';}" +
                "function exportNow(){try{var b=new Blob([JSON.stringify(db,null,2)],{type:'application/json'});var u=URL.createObjectURL(b);var a=document.createElement('a');a.href=u;a.download='favorites.json';document.body.appendChild(a);a.click();document.body.removeChild(a);}catch(e){}setSt('تم التصدير.');}" +
                "function openFileChooser(){var inp=document.getElementById('filePick');inp.value='';inp.click();}" +
                "function gLat(o){return o&&typeof o==='object'?num(o.lat!==undefined?o.lat:o.latitude):NaN;}" +
                "function gLng(o){return o&&typeof o==='object'?num(o.lng!==undefined?o.lng:(o.long!==undefined?o.long:(o.lon!==undefined?o.lon:o.longitude))):NaN;}" +
                "function addArr(arr,dg){var c=0,i=0;while(i<arr.length){var cur=arr[i],nxt=(i+1<arr.length)?arr[i+1]:null;if(cur&&typeof cur==='object'&&cur.name!==undefined&&isNaN(gLat(cur))&&nxt&&typeof nxt==='object'&&!isNaN(gLat(nxt))&&!isNaN(gLng(nxt))){var nm=String(cur.name||''),gp=ensureGroup(cur.group||nxt.group||dg||'مستورد');if(nm.indexOf('###')!==-1){var cg=nm.replace(/#+/g,'').trim();if(cg)gp=ensureGroup(cg);}db.items.push({name:nm,group:gp,lat:gLat(nxt),lng:gLng(nxt)});c++;i+=2;continue;}c+=addP(cur,dg);i++;}return c;}" +
                "function addP(obj,dg){if(!obj)return 0;if(obj instanceof Array)return addArr(obj,dg);if(typeof obj==='object'){var la=gLat(obj),lo=gLng(obj);if(!isNaN(la)&&!isNaN(lo)){db.items.push({name:String(obj.name||obj.title||obj.account||('مكان '+(db.items.length+1))),group:ensureGroup(obj.group||dg||'مستورد'),lat:la,lng:lo});return 1;}var c=0;for(var k in obj)if(obj.hasOwnProperty(k)&&obj[k] instanceof Array)c+=addArr(obj[k],dg);return c;}return 0;}" +
                "function onFileSelected(ev){var f=ev.target.files&&ev.target.files[0];if(!f)return;var fg=ensureGroup(f.name.replace(/\\.json$/i,''));var r=new FileReader();r.onload=function(e){try{var added=addP(JSON.parse(e.target.result),fg);curGrp=fg;saveAll();refreshGroupDropdowns();drawList();setSt('تم استيراد ودمج '+added+' عنصر من ('+f.name+').');}catch(err){setSt('ملف JSON غير صالح.');}};r.readAsText(f);}" +
                "refreshGroupDropdowns();drawList();" +
                "</script></body></html>";
    }
}

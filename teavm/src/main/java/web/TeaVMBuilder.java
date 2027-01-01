package web;

import com.github.xpenatan.gdx.backends.teavm.config.AssetFileHandle;
import com.github.xpenatan.gdx.backends.teavm.config.TeaBuildConfiguration;
import com.github.xpenatan.gdx.backends.teavm.config.TeaBuilder;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.vm.TeaVMOptimizationLevel;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Bien dich Mobi Army 2 sang ban Web full-viewport (kieu play.army2pro.xyz) bang LibGDX TeaVM.
 */
public class TeaVMBuilder {
    public static void main(String[] args) throws Exception {
        File distDir = new File("build/dist").getCanonicalFile();
        TeaBuildConfiguration cfg = new TeaBuildConfiguration();
        cfg.assetsPath.add(new AssetFileHandle("../assets"));
        cfg.assetFilter = (file, isDir, option) -> {
            String norm = file.replace('\\', '/').toLowerCase();
            return !norm.equals("rms") && !norm.startsWith("rms/") && !norm.contains("/rms/");
        };
        cfg.webappPath = distDir.getPath();
        cfg.htmlTitle = "Army237 Max — Web";
        cfg.useDefaultHtmlIndex = true;
        cfg.showLoadingLogo = true;
        cfg.targetType = TeaVMTargetType.JAVASCRIPT;
        cfg.targetFileName = "app.js";

        TeaBuilder.config(cfg);
        TeaVMTool tool = new TeaVMTool();
        tool.setMainClass(TeaVMLauncher.class.getName());
        tool.setOptimizationLevel(TeaVMOptimizationLevel.SIMPLE);
        tool.setObfuscated(false);
        tool.setDebugInformationGenerated(false);
        tool.setSourceMapsFileGenerated(false);
        tool.setProgressListener(null);

        boolean ok = TeaBuilder.build(tool);
        if (!ok) {
            System.err.println("[TeaVMBuilder] Build FAILED!");
            System.exit(1);
        }

        Path webappDir = distDir.toPath().resolve("webapp");
        if (Files.isDirectory(webappDir)) {
            Path logo = webappDir.resolve("assets/startup-logo.png");
            Path icon = webappDir.resolve("assets/icon.png");
            if (!Files.exists(logo) && Files.exists(icon)) {
                Files.copy(icon, logo);
            }
            Path idx = webappDir.resolve("index.html");
            String defHtml = Files.exists(idx) ? Files.readString(idx, StandardCharsets.UTF_8) : "";
            if (!defHtml.isEmpty()) {
                Files.writeString(webappDir.resolve("index.default.html"), defHtml, StandardCharsets.UTF_8);
            }
            writeConfigJs(webappDir.resolve("config.js"));
            writeFullViewportIndexHtml(idx, extractScriptTags(defHtml));
        }
        System.out.println("[TeaVMBuilder] Web build thanh cong tai: " + webappDir);
    }

    private static String extractScriptTags(String defHtml) {
        StringBuilder sb = new StringBuilder();
        int pos = 0;
        while (pos < defHtml.length()) {
            int s = defHtml.indexOf("<script", pos);
            if (s < 0) break;
            int e = defHtml.indexOf("</script>", s);
            if (e < 0) break;
            sb.append(defHtml, s, e + 9).append("\n");
            pos = e + 9;
        }
        return sb.length() > 0
                ? sb.toString()
                : "<script type=\"text/javascript\" charset=\"utf-8\" src=\"app.js.js\"></script>\n";
    }

    private static void writeConfigJs(Path configPath) throws Exception {
        String js = "// Cau hinh may chu WebSocket cho Mobi Army 2 Web (khong can build lai khi doi domain/IP)\n"
                + "(function() {\n"
                + "  var sp = new URLSearchParams(location.search);\n"
                + "  var customWs = sp.get('ws');\n"
                + "  var isLocal = (location.hostname === '127.0.0.1' || location.hostname === 'localhost');\n"
                + "  var defaultWs = isLocal\n"
                + "      ? ('ws://' + location.hostname + ':19130')\n"
                + "      : ((location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/army2-socket');\n"
                + "  window.ARMY2_CONFIG = {\n"
                + "    serverName: 'Mobiarmy237max',\n"
                + "    websocketUrl: (customWs && customWs.length > 0) ? customWs : defaultWs\n"
                + "  };\n"
                + "})();\n";
        Files.writeString(configPath, js, StandardCharsets.UTF_8);
    }

    private static void writeFullViewportIndexHtml(Path indexPath, String teaScripts) throws Exception {
        String html = "<!doctype html>\n"
                + "<html lang=\"vi\">\n"
                + "<head>\n"
                + "<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover\">\n"
                + "<title>Mobi Army 2 — Web</title>\n"
                + "<style>\n"
                + "html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#000;color:#eee;font:15px system-ui,-apple-system,Segoe UI,Roboto,sans-serif;text-align:center;user-select:none;-webkit-user-select:none}\n"
                + "#embed-army2{position:fixed;inset:0;overflow:hidden;display:flex;align-items:center;justify-content:center;background:#000}\n"
                + "#canvas{display:block;width:100%;height:100%;touch-action:none;image-rendering:-moz-crisp-edges;image-rendering:-webkit-crisp-edges;image-rendering:pixelated;image-rendering:crisp-edges;outline:none}\n"
                + "#status,#error{position:fixed;left:0;right:0;top:14px;z-index:10;margin:0;padding:10px 14px;pointer-events:none;text-shadow:0 1px 4px rgba(0,0,0,.9)}\n"
                + "#status{color:#ffe082;font-weight:600}\n"
                + "#error{color:#ff9e9e;white-space:pre-wrap}#error:empty,#status:empty{display:none}\n"
                + "#web-tools{position:fixed;right:10px;top:10px;z-index:20;display:flex;gap:6px;opacity:.38;transition:opacity .18s}\n"
                + "#web-tools:hover{opacity:1}\n"
                + "#web-tools button{background:rgba(13,34,60,.82);color:#e8f1ff;border:1px solid rgba(110,168,230,.6);border-radius:6px;padding:4px 8px;font-size:11px;font-weight:600;cursor:pointer}\n"
                + "#web-tools button:hover{background:rgba(28,70,118,.95);color:#ffd54f}\n"
                + "@media (max-width:767px){#web-tools{display:none}}\n"
                + "#army2-input-overlay{display:none;position:fixed;inset:0;z-index:9999;background:rgba(4,14,28,.62);backdrop-filter:blur(3px);align-items:flex-start;justify-content:center;padding:max(14px,env(safe-area-inset-top)) 12px 12px;touch-action:auto}\n"
                + "#army2-input-overlay.open{display:flex}\n"
                + "#army2-input-overlay.priming{display:flex;opacity:0.01}\n"
                + "#army2-input-card{width:100%;max-width:460px;background:linear-gradient(160deg,#0c2240,#12355e);border:1.5px solid #4fa3ff;border-radius:14px;padding:12px;box-shadow:0 12px 32px rgba(0,0,0,.6);text-align:left}\n"
                + "#army2-input-label{font-size:13px;font-weight:700;color:#ffe082;margin:0 0 8px 2px}\n"
                + "#army2-input-row{display:flex;gap:8px;align-items:center}\n"
                + "#army2-input-field{flex:1;min-width:0;font-size:16px;padding:10px 12px;border-radius:10px;border:1.5px solid #4fa3ff;background:#071529;color:#ffffff;outline:none;-webkit-user-select:text;user-select:text;touch-action:manipulation}\n"
                + "#army2-input-field:focus{border-color:#ffd54f;box-shadow:0 0 0 2px rgba(255,213,79,.3)}\n"
                + "#army2-input-ok,#army2-input-cancel{border:none;border-radius:10px;padding:10px 14px;font-size:14px;font-weight:700;cursor:pointer;white-space:nowrap}\n"
                + "#army2-input-ok{background:linear-gradient(135deg,#ffd54f,#ff9800);color:#261200}\n"
                + "#army2-input-cancel{background:rgba(255,255,255,.15);color:#e8f1ff}\n"
                + "</style>\n"
                + "</head>\n"
                + "<body oncontextmenu=\"return false\">\n"
                + "<div id=\"embed-army2\"><canvas id=\"canvas\" tabindex=\"0\"></canvas></div>\n"
                + "<p id=\"status\">Đang tải game…</p>\n"
                + "<p id=\"error\" role=\"alert\"></p>\n"
                + "<div id=\"army2-input-overlay\">\n"
                + "  <div id=\"army2-input-card\">\n"
                + "    <div id=\"army2-input-label\">Nhập nội dung</div>\n"
                + "    <div id=\"army2-input-row\">\n"
                + "      <input id=\"army2-input-field\" type=\"text\" enterkeyhint=\"done\" autocomplete=\"off\" autocorrect=\"off\" autocapitalize=\"none\" spellcheck=\"false\" />\n"
                + "      <button id=\"army2-input-ok\" type=\"button\">Xong</button>\n"
                + "      <button id=\"army2-input-cancel\" type=\"button\">Hủy</button>\n"
                + "    </div>\n"
                + "  </div>\n"
                + "</div>\n"
                + "<div id=\"web-tools\">\n"
                + "  <button id=\"btn-kp\" type=\"button\" title=\"Bật/tắt phím ảo (F9)\">Phím ảo</button>\n"
                + "  <button id=\"btn-fs\" type=\"button\" title=\"Toàn màn hình\">Full</button>\n"
                + "</div>\n"
                + "<script src=\"config.js\"></script>\n"
                + "<script>\n"
                + "window.addEventListener('error',function(e){document.getElementById('error').textContent=e.message||'Không tải được game. Kiểm tra kết nối.';});\n"
                + "window.addEventListener('keydown',function(e){var ae=document.activeElement;if(ae&&(ae.tagName==='INPUT'||ae.tagName==='TEXTAREA'))return;if(['ArrowUp','ArrowDown','ArrowLeft','ArrowRight','Space','F1','F2','F9'].indexOf(e.code)>=0){e.preventDefault();}},{passive:false});\n"
                + "(function(){\n"
                + "  var ov=document.getElementById('army2-input-overlay'),lb=document.getElementById('army2-input-label'),inp=document.getElementById('army2-input-field'),ok=document.getElementById('army2-input-ok'),cn=document.getElementById('army2-input-cancel');\n"
                + "  var curOk=null,curCancel=null,primeTimer=null;\n"
                + "  window.army2InputOpen=false;\n"
                + "  function applyMode(mode){\n"
                + "    var nextType=(mode===2)?'password':((mode===1)?'tel':'text');\n"
                + "    var nextIm=(mode===1)?'numeric':'text';\n"
                + "    if(inp.type!==nextType)inp.type=nextType;\n"
                + "    if(inp.inputMode!==nextIm)inp.inputMode=nextIm;\n"
                + "  }\n"
                + "  function cancelPrime(){\n"
                + "    if(primeTimer){clearTimeout(primeTimer);primeTimer=null;}\n"
                + "    if(!window.army2InputOpen){\n"
                + "      ov.classList.remove('priming');\n"
                + "      inp.blur();\n"
                + "    }\n"
                + "  }\n"
                + "  function closeBar(commit){\n"
                + "    if(primeTimer){clearTimeout(primeTimer);primeTimer=null;}\n"
                + "    if(!window.army2InputOpen)return;\n"
                + "    window.army2InputOpen=false;\n"
                + "    var val=inp.value,fnOk=curOk,fnCn=curCancel;\n"
                + "    curOk=null;curCancel=null;\n"
                + "    ov.classList.remove('open');\n"
                + "    ov.classList.remove('priming');\n"
                + "    inp.blur();\n"
                + "    var cv=document.getElementById('canvas');if(cv)cv.focus();\n"
                + "    if(commit&&fnOk)fnOk(val);else if(!commit&&fnCn)fnCn();\n"
                + "  }\n"
                + "  window.army2PrimeInput=function(mode){\n"
                + "    if(window.army2InputOpen)return;\n"
                + "    if(primeTimer){clearTimeout(primeTimer);primeTimer=null;}\n"
                + "    applyMode(mode||0);\n"
                + "    ov.classList.add('priming');\n"
                + "    try{inp.focus({preventScroll:true});}catch(e){try{inp.focus();}catch(e2){}}\n"
                + "    primeTimer=setTimeout(cancelPrime,280);\n"
                + "  };\n"
                + "  window.army2OpenInput=function(title,initial,maxLen,mode,onOk,onCancel){\n"
                + "    if(primeTimer){clearTimeout(primeTimer);primeTimer=null;}\n"
                + "    curOk=onOk;curCancel=onCancel;\n"
                + "    lb.textContent=title||'Nhập nội dung';\n"
                + "    applyMode(mode||0);\n"
                + "    inp.maxLength=(maxLen>0)?maxLen:500;\n"
                + "    inp.value=initial||'';\n"
                + "    window.army2InputOpen=true;\n"
                + "    ov.classList.remove('priming');\n"
                + "    ov.classList.add('open');\n"
                + "    try{inp.focus({preventScroll:true});}catch(e){try{inp.focus();}catch(e2){}}\n"
                + "    try{var n=inp.value.length;inp.setSelectionRange(n,n);}catch(e){}\n"
                + "  };\n"
                + "  ok.addEventListener('click',function(e){e.stopPropagation();closeBar(true);});\n"
                + "  cn.addEventListener('click',function(e){e.stopPropagation();closeBar(false);});\n"
                + "  ov.addEventListener('click',function(e){if(e.target===ov)closeBar(false);});\n"
                + "  inp.addEventListener('keydown',function(e){if(e.key==='Enter'){e.preventDefault();closeBar(true);}else if(e.key==='Escape'){e.preventDefault();closeBar(false);}});\n"
                + "})();\n"
                + "document.getElementById('btn-kp').addEventListener('click',function(){if(window.army2ToggleKeypad)window.army2ToggleKeypad();document.getElementById('canvas').focus();});\n"
                + "document.getElementById('btn-fs').addEventListener('click',function(){if(!document.fullscreenElement){document.documentElement.requestFullscreen().catch(function(){});}else{document.exitFullscreen().catch(function(){});}});\n"
                + "</script>\n"
                + teaScripts
                + "</body>\n"
                + "</html>\n";
        Files.writeString(indexPath, html, StandardCharsets.UTF_8);
    }
}

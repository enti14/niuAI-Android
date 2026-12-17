package com.niuthings.niuai

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.OpenableColumns
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.*
import java.net.*
import java.util.UUID
import java.util.concurrent.Executors

class MainActivity : Activity() {
    val navy=Color.rgb(11,17,34)
    val panel=Color.rgb(30,40,64)
    val pale=Color.rgb(41,54,79)
    val gold=Color.rgb(255,204,101)
    val white=Color.WHITE
    val muted=Color.rgb(183,195,212)
    private val ui=Handler(Looper.getMainLooper())
    private val pool=Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("niuai",Context.MODE_PRIVATE) }
    private val vault by lazy { KeyVault(this) }
    private var provider="OpenRouter"
    private var model="openai/gpt-4o-mini"
    private var name="Gast"
    private var selected=""
    private var busy=false
    private var importText=""
    private var exportText=""
    private val chats=mutableListOf<Chat>()
    private lateinit var messages:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var entry:EditText
    private lateinit var send:TextView

    data class Msg(val role:String,val content:String)
    data class Chat(val id:String,var title:String,val list:MutableList<Msg>)
    fun dp(i:Int)= (i*resources.displayMetrics.density+0.5f).toInt()
    fun bg(color:Int=panel):GradientDrawable=GradientDrawable().apply {
        setColor(color);cornerRadius=dp(16).toFloat()
        setStroke(dp(1),Color.rgb(71,86,117))
    }
    fun txt(s:String,size:Float=14f,color:Int=white):TextView=TextView(this).apply {
        text=s;textSize=size;setTextColor(color);gravity=Gravity.CENTER_VERTICAL
    }
    fun btn(s:String,action:()->Unit):TextView=txt(s).apply {
        gravity=Gravity.CENTER;setPadding(dp(13),dp(11),dp(13),dp(11))
        background=bg(pale);setOnClickListener{action()}
    }
    fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=navy;window.navigationBarColor=navy
        provider=prefs.getString("provider",provider)?:provider
        model=prefs.getString("model",model)?:model
        name=prefs.getString("name",name)?:name
        load()
        if(chats.isEmpty())newChat() else selected=prefs.getString("selected",chats[0].id)?:chats[0].id
        if(chats.none{it.id==selected}) selected=chats[0].id
        build()
    }
    private fun current()=chats.first{it.id==selected}
    private fun newChat() {
        val c=Chat(UUID.randomUUID().toString(),"Neuer Chat",mutableListOf())
        chats.add(0,c);selected=c.id;save()
    }
    private fun build() {
        val root=col();root.setBackgroundColor(navy);setContentView(root)
        val header=row().apply{setPadding(dp(9),dp(8),dp(9),dp(8))}
        header.addView(btn("☰"){chatsDialog()})
        header.addView(txt("  ✦ niuAI",23f,gold),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(btn("▦"){WidgetLab(this).open()})
        header.addView(btn("⚙"){settings()})
        root.addView(header)
        scroll=ScrollView(this)
        messages=col().apply{setPadding(dp(12),dp(14),dp(12),dp(14))}
        scroll.addView(messages)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val composer=col().apply{setPadding(dp(10),dp(8),dp(10),dp(15))}
        val tools=row()
        tools.addView(btn("＋ Datei"){importFile()})
        tools.addView(txt("  "+provider+" · "+model,11f,muted).apply {
            maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END
            setOnClickListener{providers()}
        },LinearLayout.LayoutParams(0,-2,1f))
        tools.addView(btn("⌕"){wikiDialog()})
        composer.addView(tools)
        val bar=row()
        entry=EditText(this).apply {
            hint="Frag niuAI ...";setTextColor(white);setHintTextColor(muted)
            minLines=1;maxLines=5
            background=bg(pale);setPadding(dp(12),dp(9),dp(12),dp(9))
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        bar.addView(entry,LinearLayout.LayoutParams(0,-2,1f))
        send=btn("➤"){ask()}.apply{setTextColor(navy);background=bg(gold)}
        val lp=LinearLayout.LayoutParams(dp(54),dp(52));lp.leftMargin=dp(8)
        bar.addView(send,lp)
        val bp=LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(8)
        composer.addView(bar,bp);root.addView(composer)
        render()
    }
    private fun render(){
        messages.removeAllViews()
        if(current().list.isEmpty()){
            val hero=col().apply{setPadding(dp(12),dp(75),dp(12),dp(22));gravity=Gravity.CENTER}
            hero.addView(txt("✧",68f,gold).apply{gravity=Gravity.CENTER})
            hero.addView(txt("Hallo, "+name+"!",26f).apply{gravity=Gravity.CENTER})
            hero.addView(txt("Was möchtest du heute machen?",14f,muted).apply{gravity=Gravity.CENTER})
            listOf("Erkläre mir ein Thema","Erstelle ein Quiz","Schreibe HTML-Code").forEach { example ->
                val p=LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(9)
                hero.addView(btn(example){entry.setText(example)},p)
            }
            messages.addView(hero)
        }
        current().list.forEach{m->renderMessage(m)}
        scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
    }
    private fun renderMessage(m:Msg) {
        val outer=row().apply{gravity=if(m.role=="user")Gravity.END else Gravity.START}
        val content=col().apply{setPadding(dp(12),dp(11),dp(12),dp(11));background=bg(if(m.role=="user")Color.rgb(67,56,41)else panel)}
        content.addView(txt(if(m.role=="user")name else "✦ niuAI",11f,gold))
        val chunks=m.content.split("~~~")
        chunks.forEachIndexed{i,chunk->
            if(i%2==1){
                val nl=chunk.indexOf('\n')
                val lang=if(nl>0)chunk.substring(0,nl).trim()else "txt"
                val code=if(nl>0)chunk.substring(nl+1)else chunk
                content.addView(txt(lang.uppercase(),12f,gold))
                content.addView(txt(code,12f).apply{
                    typeface=Typeface.MONOSPACE;setTextIsSelectable(true)
                    setPadding(dp(9),dp(9),dp(9),dp(9));background=bg(navy)
                })
                val actions=row()
                actions.addView(btn("Kopieren"){copy(code)})
                actions.addView(btn("Speichern"){export(code,lang)})
                content.addView(actions)
            } else if(chunk.isNotBlank()){
                val obj=try{JSONObject(chunk.trim())}catch(_:Exception){null}
                if(obj!=null&&obj.has("type"))WidgetLab(this).render(obj,content)
                else content.addView(txt(chunk.trim(),15f).apply{
                    setTextIsSelectable(true);setPadding(0,dp(9),0,dp(4))
                })
            }
        }
        if(m.role!="user")content.addView(btn("⧉ Kopieren"){copy(m.content)})
        outer.addView(content,LinearLayout.LayoutParams(0,-2,if(m.role=="user")0.85f else 0.96f))
        val pp=LinearLayout.LayoutParams(-1,-2);pp.bottomMargin=dp(12)
        messages.addView(outer,pp)
    }
    private fun ask(){
        if(busy)return
        val prompt=entry.text.toString().trim()
        if(prompt.isBlank())return
        val key=vault.get(provider)
        if(key.isBlank()){Toast.makeText(this,"API-Key in ⚙ eingeben",Toast.LENGTH_LONG).show();settings();return}
        entry.text.clear()
        val chat=current()
        if(chat.list.isEmpty())chat.title=prompt.take(42)
        chat.list.add(Msg("user",prompt))
        if(importText.isNotBlank()){
            chat.list.add(Msg("user","Textdatei vom Nutzer freigegeben:\n"+importText.take(90000)))
            importText=""
        }
        busy=true;send.text="…";save();render()
        val cid=selected
        val history=chat.list.toList()
        val p=provider;val m=model
        pool.execute{
            val answer=try{remote(p,m,key,history)}catch(e:Exception){"Fehler: "+(e.message?:"Verbindung fehlgeschlagen")}
            ui.post {
                chats.find{it.id==cid}?.list?.add(Msg("assistant",answer))
                busy=false;send.text="➤";save()
                if(selected==cid)render()
            }
        }
    }
    private fun remote(p:String,m:String,key:String,history:List<Msg>):String {
        val gemini=p=="Gemini"
        val endpoint=if(gemini)"https://generativelanguage.googleapis.com/v1beta/models/"+m+":generateContent" else "https://openrouter.ai/api/v1/chat/completions"
        val turns=JSONArray()
        if(!gemini)turns.put(JSONObject().put("role","system").put("content",
            "Du bist niuAI von niuthings. Nutze verständliche Antworten. Setze Codeblöcke zwischen drei Tilden: ~~~html und ~~~. Für Widgets nutze ein JSON Objekt mit type und title. Unterstützt: quiz, checklist, stats, progress, kanban, habit, pomodoro, heatmap, gradient, agenda, timeline, quote, flashcards, comparison, weather, table."))
        history.forEach{
            turns.put(if(gemini)JSONObject().put("role",if(it.role=="assistant")"model"else"user").put("parts",JSONArray().put(JSONObject().put("text",it.content)))
                else JSONObject().put("role",it.role).put("content",it.content))
        }
        val payload=if(gemini)JSONObject().put("contents",turns)else JSONObject().put("model",m).put("messages",turns)
        val conn=(URL(endpoint).openConnection()as HttpURLConnection).apply{
            requestMethod="POST";connectTimeout=25000;readTimeout=90000;doOutput=true
            setRequestProperty("Content-Type","application/json; charset=utf-8")
            if(gemini)setRequestProperty("x-goog-api-key",key)
            else setRequestProperty("Authorization","Bearer "+key)
        }
        try{
            conn.outputStream.use{it.write(payload.toString().toByteArray(Charsets.UTF_8))}
            val status=conn.responseCode
            val stream=if(status in 200..299)conn.inputStream else conn.errorStream?:throw Exception("HTTP "+status)
            val json=JSONObject(stream.bufferedReader().use{it.readText()})
            if(status !in 200..299)throw Exception(json.optJSONObject("error")?.optString("message","API-Fehler")?:"HTTP "+status)
            if(gemini){
                val parts=json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                return (0 until(parts?.length()?:0)).joinToString("\n"){parts?.optJSONObject(it)?.optString("text","")?:""}
            }
            return json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content","")?:"Leere Antwort"
        }finally{conn.disconnect()}
    }
    private fun settings(){
        val box=col().apply{setPadding(dp(16),dp(8),dp(16),dp(5))}
        fun field(title:String,value:String,secret:Boolean=false):EditText{
            box.addView(txt(title,12f,Color.DKGRAY))
            val edit=EditText(this).apply{
                setSingleLine(true);setText(value)
                if(secret)inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            box.addView(edit);return edit
        }
        val n=field("Anzeigename",name)
        val md=field("Modell-ID ("+provider+")",model)
        val key=field(provider+" API-Key",vault.get(provider),true)
        AlertDialog.Builder(this).setTitle("Einstellungen").setView(ScrollView(this).apply{addView(box)})
            .setNeutralButton("Provider"){_,_->providers()}.setNegativeButton("Abbrechen",null)
            .setPositiveButton("Speichern"){_,_->
                name=n.text.toString().ifBlank{"Gast"}
                model=md.text.toString().trim().ifBlank{if(provider=="Gemini")"gemini-2.0-flash"else"openai/gpt-4o-mini"}
                vault.put(provider,key.text.toString().trim());save();build()
            }.show()
    }
    private fun providers(){
        val options=arrayOf("OpenRouter","Gemini")
        AlertDialog.Builder(this).setTitle("KI-Provider").setItems(options){_,i->
            provider=options[i];model=if(provider=="Gemini")"gemini-2.0-flash"else"openai/gpt-4o-mini"
            save();build();settings()
        }.show()
    }
    private fun chatsDialog(){
        AlertDialog.Builder(this).setTitle("Chats").setItems(chats.map{it.title}.toTypedArray()){_,i->
            selected=chats[i].id;save();render()
        }.setNeutralButton("Neuer Chat"){_,_->newChat();render()}
            .setNegativeButton("Schließen",null).show()
    }
    private fun wikiDialog(){
        val edit=EditText(this).apply{hint="Wikipedia-Suchbegriff"}
        AlertDialog.Builder(this).setTitle("Websuche").setView(edit)
            .setNegativeButton("Abbrechen",null)
            .setPositiveButton("Suchen"){_,_->
                val query=edit.text.toString().trim()
                if(query.isBlank())return@setPositiveButton
                val chat=current()
                chat.list.add(Msg("user","Wikipedia: "+query));save();render()
                pool.execute {
                    val result=try {
                        val u="https://de.wikipedia.org/w/api.php?action=query&list=search&srsearch="+URLEncoder.encode(query,"UTF-8")+"&format=json&utf8=1&srlimit=5"
                        val arr=JSONObject(URL(u).openStream().bufferedReader().use{it.readText()}).getJSONObject("query").getJSONArray("search")
                        (0 until arr.length()).joinToString("\n\n"){
                            val item=arr.getJSONObject(it)
                            "• "+item.optString("title")+"\n"+item.optString("snippet").replace(Regex("<[^>]+>"),"")+
                                "\nhttps://de.wikipedia.org/wiki/"+URLEncoder.encode(item.optString("title").replace(" ","_"),"UTF-8")
                        }.ifBlank{"Keine Ergebnisse"}
                    }catch(e:Exception){"Suche fehlgeschlagen: "+e.message}
                    ui.post{chat.list.add(Msg("assistant",result));save();if(chat.id==selected)render()}
                }
            }.show()
    }
    private fun importFile(){
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
            addCategory(Intent.CATEGORY_OPENABLE);type="text/*"
        },301)
    }
    private fun export(code:String,lang:String){
        val ext=when(lang.lowercase()){
            "html"->"html";"css"->"css";"js","javascript"->"js";"python","py"->"py"
            "kotlin","kt"->"kt";"json"->"json";else->"txt"
        }
        exportText=code
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
            addCategory(Intent.CATEGORY_OPENABLE);type="text/plain"
            putExtra(Intent.EXTRA_TITLE,"niuAI-code."+ext)
        },302)
    }
    private fun copy(s:String){
        (getSystemService(Context.CLIPBOARD_SERVICE)as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("niuAI",s))
        Toast.makeText(this,"Kopiert",Toast.LENGTH_SHORT).show()
    }
    @Deprecated("Legacy activity result")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode!=RESULT_OK)return
        val uri=data?.data?:return
        if(requestCode==301){
            try{
                val size=contentResolver.query(uri,arrayOf(OpenableColumns.SIZE),null,null,null)
                    ?.use{if(it.moveToFirst()&&!it.isNull(0))it.getLong(0)else null}
                if(size!=null&&size>100000)throw Exception("Maximal 100 KB")
                val bytes=contentResolver.openInputStream(uri)?.use{it.readBytes()}?:return
                if(bytes.size>100000)throw Exception("Maximal 100 KB")
                val value=bytes.toString(Charsets.UTF_8)
                if(value.contains('\u0000'))throw Exception("Nur Textdateien")
                AlertDialog.Builder(this).setTitle("Datei an "+provider+" übermitteln?")
                    .setMessage("Beim nächsten Senden wird der Textinhalt an den KI-Anbieter übertragen.")
                    .setNegativeButton("Abbrechen",null)
                    .setPositiveButton("Zustimmen"){_,_->importText=value;Toast.makeText(this,"Datei angehängt",Toast.LENGTH_SHORT).show()}
                    .show()
            }catch(e:Exception){Toast.makeText(this,e.message,Toast.LENGTH_LONG).show()}
        }else if(requestCode==302){
            try{contentResolver.openOutputStream(uri)?.use{it.write(exportText.toByteArray(Charsets.UTF_8))}}
            catch(e:Exception){Toast.makeText(this,e.message,Toast.LENGTH_LONG).show()}
            exportText=""
        }
    }
    private fun save(){
        val a=JSONArray()
        chats.forEach{c->
            val items=JSONArray()
            c.list.forEach{items.put(JSONObject().put("role",it.role).put("content",it.content))}
            a.put(JSONObject().put("id",c.id).put("title",c.title).put("messages",items))
        }
        prefs.edit().putString("chats",a.toString()).putString("selected",selected)
            .putString("provider",provider).putString("model",model).putString("name",name).apply()
    }
    private fun load(){
        try{
            val a=JSONArray(prefs.getString("chats","[]"))
            for(i in 0 until a.length()){
                val c=a.getJSONObject(i);val msgs=mutableListOf<Msg>()
                val list=c.optJSONArray("messages")?:JSONArray()
                for(j in 0 until list.length()){
                    val v=list.getJSONObject(j);msgs.add(Msg(v.optString("role","user"),v.optString("content","")))
                }
                chats.add(Chat(c.optString("id",UUID.randomUUID().toString()),c.optString("title","Chat"),msgs))
            }
        }catch(_:Exception){chats.clear()}
    }
    override fun onDestroy(){pool.shutdown();super.onDestroy()}
}

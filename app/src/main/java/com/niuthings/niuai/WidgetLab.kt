package com.niuthings.niuai

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * Native widget laboratory. Renders widgets as Android Views, without HTML.
 * Demonstrations are local and do not claim to be real-time external data.
 */
class WidgetLab(private val app: MainActivity) {
    private val catalog = listOf(
        "kanban" to "Kanban Board",
        "habit" to "Habit Tracker",
        "pomodoro" to "Pomodoro",
        "heatmap" to "Activity Heatmap",
        "gradient" to "Gradient Studio",
        "agenda" to "Agenda",
        "steps" to "Step by Step",
        "mindmap" to "Mindmap",
        "budget" to "Budget Planner",
        "datatable" to "Filterable Table",
        "quiz" to "Quiz",
        "checklist" to "Checkliste",
        "progress" to "Fortschritt",
        "stats" to "Statistik",
        "flashcards" to "Lernkarten",
        "comparison" to "Vergleich",
        "table" to "Tabelle",
        "weather" to "Wetterkarte"
    )
    private fun box() = app.column().apply { setPadding(app.dp(12),app.dp(12),app.dp(12),app.dp(12));background=app.bg(app.panel) }
    private fun row(s:String, layout:LinearLayout){
        val t=app.txt(s,14f)
        t.setPadding(0,app.dp(6),0,app.dp(6))
        layout.addView(t)
    }
    private fun lines(array:JSONArray?, holder:LinearLayout){
        if(array==null)return
        for(i in 0 until array.length())row("• "+array.optString(i),holder)
    }
    fun open(){
        val view=ScrollView(app)
        val items=app.column().apply{setPadding(app.dp(12),app.dp(12),app.dp(12),app.dp(12))}
        view.addView(items)
        items.addView(app.txt("Interaktive Android-Widgets",19f,app.gold))
        items.addView(app.txt("Alle Widgets werden nativ dargestellt.",12f,app.muted))
        catalog.forEach{item->
            val p=LinearLayout.LayoutParams(-1,-2);p.topMargin=app.dp(8)
            items.addView(app.btn(item.second){show(item.first,item.second)},p)
        }
        AlertDialog.Builder(app).setTitle("✦ Widget-Labor").setView(view)
            .setPositiveButton("Schließen",null).show()
    }

    private fun sample(type:String, title:String): JSONObject {
        val d=JSONObject().put("type",type).put("title",title)
        when(type){
            "kanban"->d.put("columns",JSONArray().put(JSONObject().put("title","To do").put("items",JSONArray().put("Planen").put("Entwerfen"))).put(JSONObject().put("title","Doing").put("items",JSONArray().put("Testen"))).put(JSONObject().put("title","Done").put("items",JSONArray().put("Start"))))
            "habit"->d.put("habits",JSONArray().put("Lesen").put("Lernen").put("Bewegen"))
            "pomodoro"->d.put("minutes",25)
            "heatmap"->d.put("items",JSONArray().put(1).put(3).put(5).put(0).put(2).put(4).put(1))
            "gradient"->d.put("colors",JSONArray().put("#FFCB65").put("#56D6D1"))
            "agenda"->d.put("events",JSONArray().put(JSONObject().put("time","09:00").put("title","Planung")).put(JSONObject().put("time","11:30").put("title","Entwicklung")).put(JSONObject().put("time","14:00").put("title","Tests")))
            "steps"->d.put("steps",JSONArray().put("Ziel wählen").put("Umsetzen").put("Ergebnis testen"))
            "mindmap"->d.put("center","niuAI").put("branches",JSONArray().put("Design").put("Code").put("Widgets").put("Test"))
            "budget"->d.put("income",1500).put("expenses",JSONArray().put(JSONObject().put("label","Tools").put("value",45)).put(JSONObject().put("label","Hosting").put("value",15)).put(JSONObject().put("label","Design").put("value",120)))
            "datatable","table"->d.put("columns",JSONArray().put("Name").put("Rolle").put("Status")).put("rows",JSONArray().put(JSONArray().put("Alex").put("Design").put("Fertig")).put(JSONArray().put("Robin").put("Code").put("Aktiv")).put(JSONArray().put("Taylor").put("Test").put("Fertig")))
            "quiz"->d.put("question","Wofür steht HTML?").put("options",JSONArray().put("HyperText Markup Language").put("Home Tool Markup Language").put("High Text Machine Language")).put("answer",0)
            "checklist"->d.put("items",JSONArray().put("Ideen sammeln").put("Code schreiben").put("Testen"))
            "progress"->d.put("value",67).put("max",100)
            "stats"->d.put("items",JSONArray().put(JSONObject().put("label","Widgets").put("value",10)).put(JSONObject().put("label","Version").put("value","0.2")))
            "flashcards"->d.put("cards",JSONArray().put(JSONObject().put("front","CPU").put("back","Central Processing Unit")).put(JSONObject().put("front","RAM").put("back","Arbeitsspeicher")))
            "comparison"->d.put("items",JSONArray().put("Vorteil: schnelle Antworten").put("Grenze: KI kann Fehler machen"))
            "weather"->d.put("city","Beispielstadt").put("temperature",18).put("condition","Beispieldaten, keine Live-Wetterdaten")
        }
        return d
    }

    private fun show(type:String,title:String){
        val view=ScrollView(app)
        val holder=app.column().apply{setPadding(app.dp(12),app.dp(12),app.dp(12),app.dp(12))}
        view.addView(holder)
        render(sample(type,title),holder)
        AlertDialog.Builder(app).setTitle(title).setView(view).setPositiveButton("Fertig",null).show()
    }
    fun render(data:JSONObject, holder:LinearLayout){
        val type=data.optString("type","text").lowercase()
        val card=box()
        val heading=data.optString("title",type.replaceFirstChar{it.uppercase()})
        card.addView(app.txt("✦ "+heading,18f,app.gold))
        when(type) {
            "kanban" -> {
                val cols=data.optJSONArray("columns")?:JSONArray()
                for(i in 0 until cols.length()){
                    val column=cols.optJSONObject(i)?:continue
                    card.addView(app.txt(column.optString("title","Status"),15f,app.gold))
                    val entries=column.optJSONArray("items")?:JSONArray()
                    for(j in 0 until entries.length()){
                        val task=entries.optString(j)
                        val action=app.btn("▤ "+task+"  →"){Toast.makeText(app,"Aufgabe: "+task,Toast.LENGTH_SHORT).show()}
                        val p=LinearLayout.LayoutParams(-1,-2);p.bottomMargin=app.dp(5)
                        card.addView(action,p)
                    }
                }
            }
            "habit","checklist" -> {
                val habits=data.optJSONArray(if(type=="habit")"habits"else"items")?:JSONArray()
                for(i in 0 until habits.length()){
                    val check=CheckBox(app).apply{
                        text=habits.optString(i);textSize=14f;setTextColor(app.white);buttonTintList=android.content.res.ColorStateList.valueOf(app.gold)
                    }
                    card.addView(check)
                }
            }
            "pomodoro" -> {
                val minutes=data.optInt("minutes",25).coerceIn(1,180)
                val display=app.txt(String.format("%02d:00",minutes),36f,app.gold).apply{gravity=Gravity.CENTER}
                card.addView(display)
                var remain=minutes*60
                var running=false
                val handler=Handler(Looper.getMainLooper())
                val run=object:Runnable{
                    override fun run(){
                        if(!running)return
                        if(remain>0)remain-- else running=false
                        display.text=String.format("%02d:%02d",remain/60,remain%60)
                        if(running)handler.postDelayed(this,1000)
                    }
                }
                card.addView(app.btn("Start / Pause"){
                    running=!running
                    handler.removeCallbacks(run)
                    if(running)handler.postDelayed(run,1000)
                })
                card.addView(app.btn("Zurücksetzen"){
                    running=false;handler.removeCallbacks(run)
                    remain=minutes*60;display.text=String.format("%02d:00",minutes)
                })
            }
            "heatmap" -> {
                val grid=GridLayout(app).apply{columnCount=7;rowCount=1}
                val values=data.optJSONArray("items")?:JSONArray()
                for(i in 0 until 7){
                    val v=values.optInt(i,0).coerceIn(0,5)
                    val block=app.txt(" ",18f)
                    val shade=Color.rgb(25+v*13,57+v*29,75+v*12)
                    block.background=app.bg(shade)
                    val p=GridLayout.LayoutParams().apply{width=app.dp(34);height=app.dp(38);setMargins(app.dp(3),app.dp(6),app.dp(3),app.dp(6))}
                    grid.addView(block,p)
                    block.setOnClickListener{Toast.makeText(app,"Tag "+(i+1)+": "+v,Toast.LENGTH_SHORT).show()}
                }
                card.addView(grid)
            }
            "gradient" -> {
                val colors=data.optJSONArray("colors")
                val a=parseColor(colors?.optString(0),Color.rgb(255,203,101))
                val b=parseColor(colors?.optString(1),Color.rgb(86,214,209))
                val preview=View(app).apply{
                    background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(a,b)).apply{cornerRadius=app.dp(14).toFloat()}
                }
                card.addView(preview,LinearLayout.LayoutParams(-1,app.dp(110)))
                row("CSS: linear-gradient(135deg, "+colorHex(a)+", "+colorHex(b)+")",card)
            }
            "agenda" -> {
                val events=data.optJSONArray("events")?:JSONArray()
                for(i in 0 until events.length()){
                    val ev=events.optJSONObject(i)?:continue
                    row(ev.optString("time")+"  •  "+ev.optString("title"),card)
                }
            }
            "steps" -> {
                val steps=data.optJSONArray("steps")?:JSONArray()
                for(i in 0 until steps.length()){
                    val c=CheckBox(app).apply{
                        text=(i+1).toString()+". "+steps.optString(i);setTextColor(app.white)
                    }
                    card.addView(c)
                }
            }
            "mindmap" -> {
                val center=data.optString("center","Projekt")
                val central=app.txt("◇ "+center,20f,app.gold).apply{gravity=Gravity.CENTER}
                card.addView(central)
                val branches=data.optJSONArray("branches")?:JSONArray()
                for(i in 0 until branches.length())row("    ↳ "+branches.optString(i),card)
            }
            "budget" -> {
                val incoming=data.optDouble("income",0.0)
                val expenses=data.optJSONArray("expenses")?:JSONArray()
                row("Einnahmen: "+incoming,card)
                var sum=0.0
                for(i in 0 until expenses.length()){
                    val e=expenses.optJSONObject(i)?:continue
                    val value=e.optDouble("value",0.0)
                    sum+=value
                    row(e.optString("label")+"  −"+value,card)
                }
                card.addView(app.txt("Rest: "+String.format("%.2f",incoming-sum),19f,app.gold))
            }
            "datatable","table" -> {
                val cols=data.optJSONArray("columns")?:JSONArray()
                val items=data.optJSONArray("rows")?:JSONArray()
                val search=EditText(app).apply{
                    hint="Tabelle filtern"
                    setTextColor(app.white);setHintTextColor(app.muted);textSize=14f
                }
                card.addView(search)
                val results=app.column();card.addView(results)
                fun draw(filter:String){
                    results.removeAllViews()
                    val head=(0 until cols.length()).joinToString("  |  "){cols.optString(it)}
                    row(head,results)
                    for(i in 0 until items.length()){
                        val entry=items.optJSONArray(i)?:continue
                        val s=(0 until entry.length()).joinToString("  |  "){entry.optString(it)}
                        if(s.contains(filter,true))row(s,results)
                    }
                }
                search.addTextChangedListener(object:TextWatcher{
                    override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                    override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){draw(s.toString())}
                    override fun afterTextChanged(s:Editable?){}
                })
                draw("")
            }
            "quiz" -> {
                row(data.optString("question","Frage"),card)
                val opts=data.optJSONArray("options")?:JSONArray()
                val answer=data.optInt("answer",0)
                for(i in 0 until opts.length()){
                    val n=i
                    card.addView(app.btn(opts.optString(i)){
                        Toast.makeText(app,if(n==answer)"Richtig! ✓"else"Versuche es erneut",Toast.LENGTH_SHORT).show()
                    })
                }
            }
            "progress" -> {
                val max=data.optInt("max",100).coerceAtLeast(1)
                val value=data.optInt("value",0).coerceIn(0,max)
                val progress=ProgressBar(app,null,android.R.attr.progressBarStyleHorizontal).apply{
                    this.max=max;this.progress=value;progressTintList=android.content.res.ColorStateList.valueOf(app.gold)
                }
                card.addView(progress)
                row((100*value/max).toString()+" %",card)
            }
            "stats" -> {
                val a=data.optJSONArray("items")?:JSONArray()
                for(i in 0 until a.length()){
                    val obj=a.optJSONObject(i)?:continue
                    row(obj.optString("label")+"  "+obj.optString("value"),card)
                }
            }
            "flashcards" -> {
                val cards=data.optJSONArray("cards")?:JSONArray()
                var i=0
                var reveal=false
                val t=app.btn("Karte antippen")
                fun update(){
                    val obj=cards.optJSONObject(i)
                    t.text=if(obj==null)"Keine Karten"else if(reveal)obj.optString("back")else obj.optString("front")
                }
                t.setOnClickListener{reveal=!reveal;update()}
                card.addView(t)
                card.addView(app.btn("Nächste Karte"){
                    if(cards.length()>0)i=(i+1)%cards.length()
                    reveal=false;update()
                })
                update()
            }
            "comparison" -> lines(data.optJSONArray("items"),card)
            "weather" -> {
                row(data.optString("city","Ort"),card)
                card.addView(app.txt(data.optString("temperature","–")+" °C",35f,app.gold))
                row(data.optString("condition","Keine Live-Daten"),card)
            }
            else -> row(data.toString(2),card)
        }
        val p=LinearLayout.LayoutParams(-1,-2);p.topMargin=app.dp(8)
        holder.addView(card,p)
    }
    private fun parseColor(s:String?,fallback:Int):Int=try{Color.parseColor(s)}catch(_:Exception){fallback}
    private fun colorHex(color:Int)=String.format("#%06X",0xFFFFFF and color)
}

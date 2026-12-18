package com.ecomfact.app

import android.app.*
import android.os.Bundle
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.MediaStore
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("ecomfact", MODE_PRIVATE) }
    private val navy=Color.rgb(8,43,105); private val blue=Color.rgb(13,82,190); private val gold=Color.rgb(255,190,0)
    private var rooms= mutableListOf<Room>(); private var bills= mutableListOf<Bill>(); private var payments= mutableListOf<Payment>()
    private var rate=150; private var garbage=300; private var currency="FCFA"; private var currentBill:Bill?=null
    private lateinit var root: LinearLayout
    private fun today():String=SimpleDateFormat("dd/MM/yy",Locale.FRANCE).format(Date())
    private fun money(n:Int)="%,d".format(Locale.FRANCE,n).replace(',', ' ')+" $currency"

    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); load(); if(rooms.isEmpty()) setupScreen() else homeScreen() }
    private fun load(){
        rate=prefs.getInt("rate",150); garbage=prefs.getInt("garbage",300); currency=prefs.getString("currency","FCFA")?:"FCFA"
        val ra=JSONArray(prefs.getString("rooms","[]")); rooms.clear(); val debtMissing= mutableListOf<Int>(); for(i in 0 until ra.length()){val o=ra.getJSONObject(i); rooms.add(Room(o.optString("name","Ch${i+1}"),o.optInt("index",0),o.optString("phone",""),o.optInt("debt",0),o.optLong("since",0L))); if(!o.has("debt")) debtMissing.add(i)}
        val ba=JSONArray(prefs.getString("bills","[]")); bills.clear(); for(i in 0 until ba.length()){val o=ba.getJSONObject(i); bills.add(Bill(o.optLong("id"),o.optInt("room"),o.optString("roomName"),o.optString("date"),o.optInt("old"),o.optInt("new"),o.optInt("rate"),o.optInt("unpaid"),o.optInt("garbage")))}
        // Migration from version 1: retain the latest recorded unpaid amount as the opening balance.
        debtMissing.forEach { idx -> rooms.getOrNull(idx)?.debt = bills.filter { it.room==idx }.maxByOrNull { it.id }?.unpaid ?: 0 }
        val pa=JSONArray(prefs.getString("payments","[]")); payments.clear(); for(i in 0 until pa.length()){val o=pa.getJSONObject(i);payments.add(Payment(o.optLong("id"),o.optInt("room"),o.optString("date"),o.optInt("amount"),o.optString("note","")))}
    }
    private fun save(){
        val ra=JSONArray(); rooms.forEach{ra.put(JSONObject().put("name",it.name).put("index",it.index).put("phone",it.phone).put("debt",it.debt).put("since",it.since))}
        val ba=JSONArray(); bills.forEach{ba.put(JSONObject().put("id",it.id).put("room",it.room).put("roomName",it.roomName).put("date",it.date).put("old",it.oldIndex).put("new",it.newIndex).put("rate",it.rate).put("unpaid",it.unpaid).put("garbage",it.garbage))}
        val pa=JSONArray(); payments.forEach{pa.put(JSONObject().put("id",it.id).put("room",it.room).put("date",it.date).put("amount",it.amount).put("note",it.note))}
        prefs.edit().putString("rooms",ra.toString()).putString("bills",ba.toString()).putString("payments",pa.toString()).putInt("rate",rate).putInt("garbage",garbage).putString("currency",currency).apply()
    }
    private fun base(title:String):LinearLayout{
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(246,248,252))}
        val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(18,16,18,16);setBackgroundColor(navy)}
        val logo=ImageView(this).apply{setImageResource(R.drawable.ecomfact_logo);layoutParams=LinearLayout.LayoutParams(42,42)}
        val label=TextView(this).apply{text=title;setTextColor(Color.WHITE);textSize=20f;setTypeface(null,1);setPadding(12,0,0,0)}
        header.addView(logo);header.addView(label);root.addView(header)
        val scroll=ScrollView(this); val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,16,16,28)};scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root); body=content; return content
    }
    private lateinit var body:LinearLayout
    private fun text(s:String,size:Float=15f,bold:Boolean=false,color:Int=Color.DKGRAY):TextView=TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)setTypeface(null,1);setPadding(2,7,2,7)}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun field(hint:String,value:String="",numeric:Boolean=false,fill:Int=Color.WHITE,stroke:Int=Color.LTGRAY,strokeWidth:Int=1):EditText=EditText(this).apply{this.hint=hint;setText(value);textSize=16f;setSingleLine(true);setPadding(dp(12),dp(10),dp(12),dp(10));background=rounded(fill,stroke,strokeWidth,dp(10).toFloat());if(numeric)inputType=android.text.InputType.TYPE_CLASS_NUMBER}
    private fun rounded(fill:Int,stroke:Int=fill,strokeWidth:Int=1,radius:Float=14f):GradientDrawable=GradientDrawable().apply{setColor(fill);cornerRadius=radius;setStroke(strokeWidth,stroke)}
    private fun button(label:String,action:()->Unit, color:Int=blue):Button=Button(this).apply{text=label;isAllCaps=false;setTextColor(Color.WHITE);background=rounded(color,color);setPadding(12,5,12,5);setOnClickListener{action()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=8;bottomMargin=5}}
    private fun gap(){body.addView(View(this),LinearLayout.LayoutParams(1,10))}
    private fun setupScreen(count0:Int=1,rate0:Int=150,garbage0:Int=300){
        val b=base("Bienvenue sur EcomFact")
        b.addView(text("Paramétrage initial",22f,true,navy))
        b.addView(text("Étape 1 sur 2 : informations générales",14f,false,Color.GRAY))
        b.addView(text("Combien de chambres souhaitez-vous gérer ? (maximum 10)"))
        val spinner=Spinner(this);spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,(1..10).map{it.toString()+" chambre(s)"});spinner.setSelection(count0-1);b.addView(spinner)
        b.addView(text("Tarif du kWh (FCFA)"));val r=field("150",rate0.toString(),true,Color.rgb(240,246,255),Color.rgb(150,185,240),dp(2));b.addView(r)
        b.addView(text("Montant de la vidange de la poubelle (par chambre)"));val g=field("300",garbage0.toString(),true,Color.rgb(240,246,255),Color.rgb(150,185,240),dp(2));b.addView(g)
        b.addView(text("Devise utilisée : FCFA (par défaut)"))
        b.addView(button("Suivant : définir les chambres",{
            val rr=r.text.toString().toIntOrNull();val gg=g.text.toString().toIntOrNull()
            if(rr==null||rr<0||gg==null||gg<0){toast("Vérifiez le tarif et le montant de la poubelle.");return@button}
            val n=spinner.selectedItemPosition+1
            roomsForm(n,"Configuration des chambres","Valider et commencer",emptyList(),{setupScreen(n,rr,gg)}){list->rate=rr;garbage=gg;rooms.clear();rooms.addAll(list);save();homeScreen()}
        },Color.rgb(15,145,75)))
    }
    private val pastelFill=listOf(Color.rgb(232,240,254),Color.rgb(230,246,236),Color.rgb(255,243,224),Color.rgb(252,232,240),Color.rgb(240,234,252))
    private val pastelStroke=listOf(Color.rgb(150,185,240),Color.rgb(140,205,165),Color.rgb(240,195,120),Color.rgb(235,165,190),Color.rgb(185,165,235))
    // Formulaire unique : nom, index initial et contact de toutes les chambres, validés en un seul clic.
    private fun roomsForm(count:Int,title:String,submit:String,current:List<Room>,onBack:()->Unit,onValidate:(List<Room>)->Unit){
        val b=base(title)
        b.addView(text("Renseignez le nom du responsable et l’index initial du compteur de chaque chambre, puis validez une seule fois.",15f))
        if(count<current.size)b.addView(text("⚠ Les chambres ${count+1} à ${current.size} seront retirées.",14f,true,Color.rgb(180,45,45)))
        gap()
        val names=mutableListOf<EditText>();val indexes=mutableListOf<EditText>();val phones=mutableListOf<EditText>()
        for(i in 0 until count){
            val room=current.getOrNull(i);val fill=pastelFill[i%pastelFill.size];val stroke=pastelStroke[i%pastelStroke.size]
            val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(12),dp(14),dp(14));background=rounded(fill,stroke,dp(1),dp(16).toFloat())}
            card.addView(text("Chambre ${i+1}",18f,true,navy))
            fun label(t:String)=text(t,13f,true,Color.rgb(70,80,100))
            val n=field("Prénom / nom du responsable",room?.name?:"",false,Color.WHITE,stroke,dp(2))
            val ix=field("Index initial du compteur",(room?.index?:0).toString(),true,Color.WHITE,stroke,dp(2))
            val ph=field("Téléphone (facultatif)",room?.phone?.ifBlank{"00228"}?:"00228",false,Color.WHITE,stroke,dp(2))
            card.addView(label("Nom du responsable"));card.addView(n);card.addView(label("Index initial"));card.addView(ix);card.addView(label("Téléphone (facultatif)"));card.addView(ph)
            names.add(n);indexes.add(ix);phones.add(ph)
            b.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
        }
        b.addView(button(submit,{
            var firstError:EditText?=null
            for(i in 0 until count){
                if(names[i].text.isBlank()){names[i].error="Nom obligatoire";if(firstError==null)firstError=names[i]}
                val v=indexes[i].text.toString().toIntOrNull()
                if(v==null||v<0){indexes[i].error="Index invalide";if(firstError==null)firstError=indexes[i]}
            }
            if(firstError!=null){firstError.requestFocus();toast("Complétez les champs signalés.");return@button}
            val now=System.currentTimeMillis()
            onValidate((0 until count).map{i->
                val old=current.getOrNull(i);val phone=phones[i].text.toString().trim().let{if(it=="00228")"" else it}
                Room(names[i].text.toString().trim(),indexes[i].text.toString().toInt(),phone,old?.debt?:0,old?.since?:now)
            })
        },Color.rgb(15,145,75)))
        b.addView(button("Retour",onBack,navy))
    }
    private fun homeScreen(){val b=base("EcomFact – Tableau de bord");b.addView(text("Vos factures d’électricité, simplement.",18f,true,navy));b.addView(text("${rooms.size} chambre(s) • ${money(rate)} / kWh • Poubelle : ${money(garbage)}"))
        b.addView(button("＋  Établir de nouvelles factures",{newBillsScreen()},Color.rgb(15,145,75)))
        b.addView(button("Voir toutes les factures (${bills.size})",{historyScreen()}))
        b.addView(button("💰  Recouvrement",{collectionScreen()},Color.rgb(15,125,85)))
        b.addView(button("⚙  Paramètres",{settingsScreen()},navy))
        b.addView(text("Dernières factures",18f,true,navy));bills.takeLast(5).asReversed().forEach{bill->val row=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(12,8,12,8);background=rounded(Color.WHITE,Color.LTGRAY)};row.addView(text("Ch${bill.room+1} – ${bill.roomName}",16f,true,navy));row.addView(text("${bill.date} • ${money(bill.total)}"));row.setOnClickListener{invoiceScreen(bill)};b.addView(row);gap()}
    }
    private fun newBillsScreen(){val b=base("Nouvelles factures");val date=today();val deadline=Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,2)}.time.let{SimpleDateFormat("dd/MM/yy",Locale.FRANCE).format(it)};b.addView(text("Date d’établissement : $date",16f,true,navy));b.addView(text("Délai de paiement : $deadline (+ 2 jours)"));val news= mutableListOf<EditText>()
        rooms.forEachIndexed{i,room->b.addView(text("Ch${i+1} – ${room.name}",18f,true,navy));b.addView(text("Ancien index : ${room.index}"));b.addView(text("Nouvel index"));val n=field("Nouvel index",room.index.toString(),true);news.add(n);b.addView(n);b.addView(text(if(room.debt<0)"Avance à déduire : ${money(-room.debt)}" else "Impayé reporté automatiquement : ${money(room.debt)}",14f,true,Color.rgb(180,75,25)));gap()}
        b.addView(text("Les paiements reçus dans Recouvrement sont automatiquement déduits du solde. Le reste dû sera reporté sur la prochaine facture.",13f,false,Color.DKGRAY))
        b.addView(button("Valider et créer toutes les factures",{
            val values=news.map{it.text.toString().toIntOrNull()};if(values.any{it==null}||values.indices.any{values[it]!!<rooms[it].index}){toast("Index invalide : le nouvel index doit être supérieur ou égal à l'ancien.");return@button}
            rooms.indices.forEach{i->val room=rooms[i];val energy=(values[i]!!-room.index)*rate;val carriedDebt=room.debt;bills.add(Bill(System.currentTimeMillis()+i,i,room.name,date,room.index,values[i]!!,rate,carriedDebt,garbage));room.index=values[i]!!;room.debt += energy+garbage};save();toast("${rooms.size} facture(s) créée(s). Les soldes sont suivis dans Recouvrement.");historyScreen()
        },Color.rgb(15,145,75)));b.addView(button("Annuler",{homeScreen()},navy))
    }
    private fun collectionScreen(){
        val b=base("Recouvrement des impayés")
        b.addView(text("Suivi des paiements par chambre",20f,true,navy))
        b.addView(text("Saisissez chaque règlement reçu. Le montant payé est déduit du solde restant et le reliquat sera automatiquement reporté sur la prochaine facture.",14f))
        rooms.forEachIndexed{i,room->
            val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(12,10,12,10);background=rounded(Color.WHITE,Color.LTGRAY)}
            card.addView(text("Ch${i+1} – ${room.name}",17f,true,navy))
            card.addView(text(if(room.debt<0)"Avance du locataire : ${money(-room.debt)}" else "Solde impayé : ${money(room.debt)}",16f,true,if(room.debt>0)Color.rgb(180,65,35) else Color.rgb(15,135,75)))
            card.addView(button("＋ Enregistrer un paiement",{paymentDialog(i)},Color.rgb(15,125,85)))
            b.addView(card);gap()
        }
        b.addView(text("Historique des règlements",18f,true,navy))
        val recent=payments.asReversed()
        if(recent.isEmpty()) b.addView(text("Aucun paiement enregistré pour le moment."))
        recent.forEach{p->b.addView(text("${rooms.getOrNull(p.room)?.let{"Ch${p.room+1} – ${it.name}"}?:"Chambre"} • ${p.date} : ${money(p.amount)}${p.note.takeIf{it.isNotBlank()}?.let{" • ${it}"}?:""}"))}
        b.addView(button("Retour à l’accueil",{homeScreen()},navy))
    }
    private fun paymentDialog(roomIndex:Int){
        val room=rooms[roomIndex]
        if(room.debt<=0){toast("Aucun impayé pour cette chambre.");return}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)}
        box.addView(text("Ch${roomIndex+1} – ${room.name}",17f,true,navy))
        box.addView(text("Solde actuel : ${money(room.debt)}",15f,true,Color.rgb(180,65,35)))
        val amount=field("Montant reçu", "", true);val note=field("Observation (facultatif)");box.addView(amount);box.addView(note)
        AlertDialog.Builder(this).setTitle("Nouveau règlement").setView(box).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer le paiement"){_,_->
            val paid=amount.text.toString().toIntOrNull()
            if(paid==null||paid<=0||paid>room.debt){toast("Montant invalide. Saisissez un montant entre 1 et ${room.debt}.");return@setPositiveButton}
            room.debt-=paid;payments.add(Payment(System.currentTimeMillis(),roomIndex,today(),paid,note.text.toString().trim()));save();toast("Paiement de ${money(paid)} enregistré. Reste dû : ${money(room.debt)}");collectionScreen()
        }.show()
    }
    private fun historyScreen(){val b=base("Toutes les factures");if(bills.isEmpty())b.addView(text("Aucune facture pour le moment."));bills.asReversed().forEach{bill->val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(12,10,12,10);background=rounded(Color.WHITE,Color.LTGRAY)};card.addView(text("Ch${bill.room+1} – ${bill.roomName}",17f,true,navy));card.addView(text("${bill.date} • ${bill.consumption} kWh • ${money(bill.total)}"));card.addView(button("Ouvrir la facture",{invoiceScreen(bill)}));b.addView(card);gap()};b.addView(button("Retour à l’accueil",{homeScreen()},navy))}
    private fun settingsScreen(){val b=base("Paramètres avancés");b.addView(text("Modifier les tarifs et informations",19f,true,navy));b.addView(text("Prix du kWh (FCFA)"));val r=field("Tarif",rate.toString(),true);b.addView(r);b.addView(text("Vidange poubelle par chambre (FCFA)"));val g=field("Poubelle",garbage.toString(),true);b.addView(g);b.addView(text("Devise"));val c=Spinner(this);c.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("FCFA","EUR","USD"));c.setSelection(listOf("FCFA","EUR","USD").indexOf(currency).coerceAtLeast(0));b.addView(c)
        b.addView(button("Enregistrer les tarifs",{val nr=r.text.toString().toIntOrNull();val ng=g.text.toString().toIntOrNull();if(nr==null||ng==null||nr<0||ng<0){toast("Montants invalides");return@button};rate=nr;garbage=ng;currency=c.selectedItem.toString();save();toast("Paramètres mis à jour");homeScreen()}))
        b.addView(text("Chambres",18f,true,navy));b.addView(text("Nombre de chambres à gérer"))
        val sp=Spinner(this);sp.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,(1..10).map{ "$it chambre(s)" });sp.setSelection((rooms.size-1).coerceAtLeast(0));b.addView(sp)
        b.addView(button("Configurer les chambres (noms, index, contacts)",{
            roomsForm(sp.selectedItemPosition+1,"Configuration des chambres","Valider les chambres",rooms.toList(),{settingsScreen()}){list->rooms.clear();rooms.addAll(list);save();toast("Chambres mises à jour");homeScreen()}
        },navy))
        b.addView(button("Modifier / supprimer les factures",{historyScreen()}));b.addView(button("Réinitialiser toute l’application",{AlertDialog.Builder(this).setTitle("Réinitialisation").setMessage("Toutes les chambres et factures seront supprimées. Continuer ?").setNegativeButton("Annuler",null).setPositiveButton("Réinitialiser"){_,_->prefs.edit().clear().apply();rooms.clear();bills.clear();payments.clear();setupScreen()}.show()},Color.rgb(180,45,45)));b.addView(button("Retour",{homeScreen()},navy))
    }
    private fun invoiceScreen(bill:Bill){currentBill=bill;val b=base("Facture – Ch${bill.room+1}");val invoice=invoiceView(bill);b.addView(invoice);b.addView(button("Enregistrer la facture dans la galerie (PNG)",{savePng(bill,invoice)} ,Color.rgb(15,145,75)));b.addView(button("Envoyer à ${bill.roomName} (WhatsApp)",{sharePng(bill,invoice)}));b.addView(button("Modifier cette facture",{editBill(bill)} ,navy));b.addView(button("Retour aux factures",{historyScreen()},navy))}
    private fun invoiceView(x:Bill):LinearLayout{val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(14,14,14,14);background=rounded(Color.WHITE,Color.LTGRAY)};card.addView(text("ECOMFACT  |  FACTURE D’ÉLECTRICITÉ",17f,true,navy));card.addView(text("Ch${x.room+1} – ${x.roomName}",20f,true,navy));card.addView(text("${x.date}                                      1 kWh = ${x.rate} $currency"));val due=Calendar.getInstance().apply{time=SimpleDateFormat("dd/MM/yy",Locale.FRANCE).parse(x.date)?:Date();add(Calendar.DAY_OF_YEAR,2)}.time;val dueStr=SimpleDateFormat("dd/MM/yy",Locale.FRANCE).format(due)
        fun line(label:String,value:String,highlight:Boolean=false){val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(8,7,8,7);background=rounded(if(highlight)Color.rgb(255,239,215) else Color.rgb(245,247,250),Color.LTGRAY)};row.addView(text(label,14f,highlight,Color.DKGRAY),LinearLayout.LayoutParams(0,-2,1f));row.addView(text(value,14f,true,Color.BLACK));card.addView(row)}
        line("NOUVEL INDEX",x.newIndex.toString());line("ANCIEN INDEX",x.oldIndex.toString());line("CONSOMMATION",x.consumption.toString(),true);line("TOTAL 1",money(x.energy));line(if(x.unpaid<0)"AVANCE DÉDUITE" else "IMPAYÉ",money(x.unpaid));line("POUBELLE",money(x.garbage));line("À PAYER AVANT LE $dueStr",money(x.total),true);card.addView(text("Date d’établissement : ${x.date}",12f,false,Color.DKGRAY));return card}
    private fun editBill(x:Bill){val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)};val name=field("Responsable",x.roomName);val old=field("Ancien index",x.oldIndex.toString(),true);val new=field("Nouvel index",x.newIndex.toString(),true);val debt=field("Impayé",x.unpaid.toString(),true);debt.inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED;debt.isEnabled=isLatestBill(bills,x);val gar=field("Poubelle",x.garbage.toString(),true);val rt=field("Tarif kWh",x.rate.toString(),true);listOf(name,old,new,debt,gar,rt).forEach{box.addView(it)};AlertDialog.Builder(this).setTitle("Modifier la facture").setView(box).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer"){_,_->val vals=listOf(old,new,debt,gar,rt).map{it.text.toString().toIntOrNull()};if(name.text.isBlank()||vals.any{it==null}||listOf(vals[0],vals[1],vals[3],vals[4]).any{it!!<0}||vals[1]!!<vals[0]!!){toast("Valeurs invalides");return@setPositiveButton};val before=x.copy();x.roomName=name.text.toString();x.oldIndex=vals[0]!!;x.newIndex=vals[1]!!;x.unpaid=vals[2]!!;x.garbage=vals[3]!!;x.rate=vals[4]!!;applyBillEdit(rooms.getOrNull(x.room),bills,before,x);save();invoiceScreen(x)}.setNeutralButton("Supprimer"){_,_->deleteBill(rooms.getOrNull(x.room),bills,x);save();toast("Facture supprimée, solde mis à jour.");historyScreen()}.show()}
    private fun renderBitmap(view:View):Bitmap{view.measure(View.MeasureSpec.makeMeasureSpec(900,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));view.layout(0,0,view.measuredWidth,view.measuredHeight);val bmp=Bitmap.createBitmap(view.measuredWidth,view.measuredHeight,Bitmap.Config.ARGB_8888);view.draw(Canvas(bmp));return bmp}
    private fun savePng(x:Bill,v:View){try{val bmp=renderBitmap(v);val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"EcomFact_Ch${x.room+1}_${x.date.replace('/','-')}.png");put(MediaStore.Images.Media.MIME_TYPE,"image/png");put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/EcomFact")};val uri=contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:throw Exception("Galerie inaccessible");contentResolver.openOutputStream(uri)?.use{bmp.compress(Bitmap.CompressFormat.PNG,100,it)};toast("Facture enregistrée dans Pictures/EcomFact") }catch(e:Exception){toast("Enregistrement impossible : ${e.message}")}}
    private fun sharePng(x:Bill,v:View){try{val bmp=renderBitmap(v);val dir=File(cacheDir,"shared").apply{mkdirs()};val file=File(dir,"EcomFact_Ch${x.room+1}.png");file.outputStream().use{bmp.compress(Bitmap.CompressFormat.PNG,100,it)};val uri=FileProvider.getUriForFile(this,"$packageName.provider",file);val send=Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,"Facture d’électricité – Ch${x.room+1} ${x.roomName}${rooms.getOrNull(x.room)?.phone?.takeIf{it.isNotBlank()}?.let{" • Téléphone : $it"}?:""}");addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)};try{send.setPackage("com.whatsapp");startActivity(send)}catch(_:Exception){send.setPackage(null);startActivity(Intent.createChooser(send,"Envoyer la facture"))}}catch(e:Exception){toast("Partage impossible : ${e.message}")}}
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    override fun onBackPressed(){if(rooms.isEmpty())super.onBackPressed() else homeScreen()}
}

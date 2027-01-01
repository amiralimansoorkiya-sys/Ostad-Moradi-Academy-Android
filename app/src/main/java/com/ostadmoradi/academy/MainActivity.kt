package com.ostadmoradi.academy

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val navy=Color.rgb(16,42,86); private val gold=Color.rgb(215,185,90)
    private val ink=Color.rgb(31,42,58); private val bg=Color.rgb(245,247,251)
    private lateinit var body:LinearLayout
    private var tab="خانه"
    private val prefs by lazy { getSharedPreferences("academy_content",MODE_PRIVATE) }
    private val io = Executors.newSingleThreadExecutor()
    private val apiBase get() = prefs.getString("api_base", "") ?: ""
    private val adminToken get() = prefs.getString("admin_token", "") ?: ""
    private val terms=mutableListOf<String>(); private val lessons=mutableListOf<String>()
    private val words=mutableListOf<String>(); private val questions=mutableListOf<String>()
    private val materials=mutableListOf<String>()
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);load();build();syncPublicContent()}
    private fun load(){
        terms.addAll(prefs.getStringSet("terms",setOf("ترم مقدماتی","ترم پایه","ترم متوسط"))?:emptySet())
        lessons.addAll(prefs.getStringSet("lessons",setOf("الفبا و تلفظ","معرفی خود","افعال to be"))?:emptySet())
        words.addAll(prefs.getStringSet("words",setOf("Hello | سلام | هِلو","Thank you | متشکرم | ثَنک یو","Welcome | خوش آمدید | وِلکَم"))?:emptySet())
        questions.addAll(prefs.getStringSet("questions",setOf("معنی Apple چیست؟ | سیب | پرتقال | موز | کتاب | 1","گزینه درست را انتخاب کنید: I ___ a student. | am | is | are | be | 1"))?:emptySet())
        materials.addAll(prefs.getStringSet("materials",emptySet())?:emptySet())
    }
    private fun save(){prefs.edit().putStringSet("terms",terms.toSet()).putStringSet("lessons",lessons.toSet()).putStringSet("words",words.toSet()).putStringSet("questions",questions.toSet()).putStringSet("materials",materials.toSet()).apply()}
    private fun build(){
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg);layoutDirection=View.LAYOUT_DIRECTION_RTL}
        val scroll=ScrollView(this);body=LinearLayout(this).apply{orientation=1;setPadding(18,18,18,24)}
        scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav=LinearLayout(this).apply{setBackgroundColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(2,6,2,6)}
        listOf("خانه","ترم‌ها","لغات","آزمون","مدیریت").forEach{n->nav.addView(Button(this).apply{text=n;textSize=11f;isAllCaps=false;setTextColor(if(tab==n)navy else Color.DKGRAY);setOnClickListener{tab=n;render()}},LinearLayout.LayoutParams(0,-2,1f))}
        root.addView(nav);setContentView(root);render()
    }
    private fun render(){body.removeAllViews();when(tab){
        "ترم‌ها"->{heading("ترم‌ها و دوره‌ها","ساختار آموزش زبان انگلیسی");manage(terms,"ترم")}
        "لغات"->{heading("بانک واژگان","هر مورد را به شکل English | معنی فارسی | تلفظ وارد کنید");manage(words,"لغت")}
        "آزمون"->quiz()
        "مدیریت"->admin()
        else->home()
    }}
    private fun home(){
        val hero=LinearLayout(this).apply{orientation=1;setPadding(22,25,22,25);background=rounded(navy,24)}
        label(hero,"OSTAD MORADI ACADEMY",12,gold,true);label(hero,"آموزش حرفه‌ای زبان انگلیسی",23,Color.WHITE,true);label(hero,"از اولین کلمه تا مکالمه روان",14,Color.WHITE,false);body.addView(hero,lp())
        heading("داشبورد آموزشی","به مسیر یادگیری خود ادامه دهید")
        listOf("ترم‌ها و دوره‌ها" to "ترم‌ها","بانک لغات" to "لغات","آزمون و تعیین سطح" to "آزمون","پنل مدیریت" to "مدیریت").forEach{(t,d)->val c=card();label(c,t,18,ink,true);label(c,"برای مشاهده و مدیریت وارد شوید",13,Color.GRAY,false);c.setOnClickListener{tab=d;render()};body.addView(c,lp(9))}
        label(body,if(apiBase.isBlank()) "سرور هنوز تنظیم نشده؛ داده‌ها فعلاً روی همین دستگاه هستند." else "نشانی سرور: $apiBase",12,Color.GRAY,false)
    }
    private fun admin(){
        heading("پنل مدیریت","ساخت و ویرایش محتوای آموزشی")
        body.addView(Button(this).apply{text="تنظیم نشانی سرور";isAllCaps=false;setOnClickListener{serverSettings()}},lp(6))
        body.addView(Button(this).apply{text=if(adminToken.isBlank()) "ورود مدیر سرور" else "خروج از حساب مدیر";isAllCaps=false;setOnClickListener{if(adminToken.isBlank()) adminLogin() else {prefs.edit().remove("admin_token").apply();render()}}},lp(6))
        body.addView(Button(this).apply{text="همگام‌سازی با سرور";isAllCaps=false;setOnClickListener{syncNow()}},lp(6))
        label(body,"محتوا را از همین برنامه بسازید. برای انتشار هم‌زمان روی گوشی همه دانش‌آموزان، اتصال امن سرور و ورود مدیر لازم است.",13,Color.DKGRAY,false)
        listOf("مدیریت ترم‌ها" to terms,"مدیریت درس‌ها" to lessons,"مدیریت واژگان" to words,"سازنده آزمون و تعیین سطح" to questions,"منابع و پیوست‌ها" to materials).forEach{(name,list)->val c=card();label(c,name,17,ink,true);c.addView(Button(this).apply{text="افزودن مورد";isAllCaps=false;setOnClickListener{add(list,name)}});c.addView(Button(this).apply{text="مشاهده و ویرایش";isAllCaps=false;setOnClickListener{tab=when(list){terms->"ترم‌ها";words->"لغات";questions->"آزمون";else->"مدیریت"};if(list===lessons)showList(list,name) else render()}});body.addView(c,lp(9))}
    }
    private fun manage(list:MutableList<String>,kind:String){body.addView(Button(this).apply{text="＋ افزودن $kind";isAllCaps=false;setOnClickListener{add(list,kind)}},lp(8));showList(list,kind)}
    private fun showList(list:MutableList<String>,kind:String){list.toList().forEach{v->val c=card();label(c,v,15,ink,true);val row=LinearLayout(this).apply{gravity=Gravity.END};row.addView(Button(this).apply{text="ویرایش";isAllCaps=false;setOnClickListener{edit(list,kind,v)}});row.addView(Button(this).apply{text="حذف";isAllCaps=false;setOnClickListener{list.remove(v);save();render()}});c.addView(row);body.addView(c,lp(7))}}
    private fun add(list:MutableList<String>,kind:String)=edit(list,kind,null)
    private fun edit(list:MutableList<String>,kind:String,old:String?){
        val box=LinearLayout(this).apply{orientation=1;setPadding(8,4,8,4)}
        val input=EditText(this).apply{setText(old?:"");hint=when(kind){ "لغت"->"English | معنی فارسی | تلفظ";"سازنده آزمون و تعیین سطح"->"سؤال | گزینه۱ | گزینه۲ | گزینه۳ | گزینه۴ | شماره پاسخ درست (۱ تا ۴)";else->"عنوان یا متن را وارد کنید"};minLines=2}
        box.addView(input)
        AlertDialog.Builder(this).setTitle(if(old==null)"افزودن $kind" else "ویرایش $kind").setView(box)
            .setPositiveButton("ذخیره"){_,_->val v=input.text.toString().trim();if(v.isNotEmpty()){if(old!=null)list.remove(old);list.add(v);save();render()}}
            .setNegativeButton("انصراف",null).show()
    }
    private fun quiz(){
        heading("آزمون و تعیین سطح","آزمون بر اساس سؤالاتی که مدیر ثبت کرده است")
        if(questions.isEmpty()){label(body,"هنوز سؤالی ثبت نشده است. از پنل مدیریت سؤال اضافه کنید.",14,Color.GRAY,false);return}
        val start=Button(this).apply{text="شروع آزمون";isAllCaps=false;setOnClickListener{runQuiz(0,0)}};body.addView(start,lp())
        label(body,"مدیر می‌تواند سؤال‌ها را با چهار گزینه و شماره پاسخ صحیح ثبت کند.",12,Color.GRAY,false)
    }
    private fun runQuiz(index:Int,score:Int){
        if(index>=questions.size){AlertDialog.Builder(this).setTitle("نتیجه آزمون").setMessage("پاسخ صحیح: $score از ${questions.size}\nاین نتیجه صرفاً تمرینی است و سطح‌بندی استاندارد CEFR نیست.").setPositiveButton("باشه",null).show();return}
        val p=questions[index].split("|").map{it.trim()}
        if(p.size<6){AlertDialog.Builder(this).setMessage("ساختار سؤال نامعتبر است. سؤال را در پنل مدیریت اصلاح کنید.").setPositiveButton("باشه",null).show();return}
        val options=p.slice(1..4);var selected=-1
        val rg=RadioGroup(this).apply{orientation=1};options.forEachIndexed{i,s->rg.addView(RadioButton(this).apply{text=s;id=i})}
        val box=LinearLayout(this).apply{orientation=1;setPadding(12,8,12,8)};box.addView(TextView(this).apply{text="${index+1}. ${p[0]}";textSize=18f;setTextColor(ink)});box.addView(rg)
        rg.setOnCheckedChangeListener{_,id->selected=id}
        AlertDialog.Builder(this).setTitle("آزمون تعیین سطح").setView(box).setCancelable(false).setPositiveButton(if(index==questions.lastIndex)"پایان" else "سؤال بعد"){_,_->runQuiz(index+1,score+if(selected==p[5].toIntOrNull()?.minus(1))1 else 0)}.show()
    }

    private fun serverSettings(){
        val input=EditText(this).apply{setText(apiBase);hint="https://your-worker.workers.dev";inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI}
        AlertDialog.Builder(this).setTitle("تنظیم سرور مستقل آکادمی").setMessage("نشانی Worker را پس از انتشار وارد کنید.")
            .setView(input).setPositiveButton("ذخیره"){_,_->prefs.edit().putString("api_base",input.text.toString().trim().trimEnd('/')).apply();render()}
            .setNegativeButton("انصراف",null).show()
    }
    private fun adminLogin(){
        if(apiBase.isBlank()){serverSettings();return}
        val box=LinearLayout(this).apply{orientation=1;setPadding(8,4,8,4)}
        val user=EditText(this).apply{hint="نام کاربری"}
        val pass=EditText(this).apply{hint="رمز عبور";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
        box.addView(user);box.addView(pass)
        AlertDialog.Builder(this).setTitle("ورود مدیر").setView(box).setPositiveButton("ورود"){_,_->
            io.execute { try { val token=AcademyApi.login(apiBase,user.text.toString(),pass.text.toString());prefs.edit().putString("admin_token",token).apply();runOnUiThread{Toast.makeText(this,"ورود مدیر موفق بود",Toast.LENGTH_LONG).show();render()} }
                catch(e:Exception){runOnUiThread{Toast.makeText(this,e.message ?: "ورود ناموفق",Toast.LENGTH_LONG).show()}} }
        }.setNegativeButton("انصراف",null).show()
    }
    private fun syncNow(){
        if(apiBase.isBlank()){serverSettings();return}
        if(adminToken.isBlank()){adminLogin();return}
        io.execute { try {
            AcademyApi.saveContent(apiBase,adminToken,terms,lessons,words,questions,materials)
            runOnUiThread{Toast.makeText(this,"محتوا با سرور همگام شد",Toast.LENGTH_LONG).show()}
        } catch(e:Exception){runOnUiThread{Toast.makeText(this,e.message ?: "همگام‌سازی ناموفق",Toast.LENGTH_LONG).show()}} }
    }
    private fun syncPublicContent(){
        if(apiBase.isBlank()) return
        io.execute { try {
            val data=AcademyApi.loadPublished(apiBase)
            runOnUiThread {
                terms.clear();terms.addAll(AcademyApi.values(data,"terms"))
                lessons.clear();lessons.addAll(AcademyApi.values(data,"lessons"))
                words.clear();words.addAll(AcademyApi.values(data,"words"))
                questions.clear();questions.addAll(AcademyApi.values(data,"questions"))
                materials.clear();materials.addAll(AcademyApi.values(data,"materials"))
                save();if(tab!="مدیریت")render()
            }
        } catch(_:Exception) { }
        }
    }
    override fun onDestroy(){io.shutdown();super.onDestroy()}

    private fun heading(t:String,s:String){label(body,t,24,navy,true);label(body,s,13,Color.GRAY,false)}
    private fun card()=LinearLayout(this).apply{orientation=1;setPadding(15,13,15,13);background=rounded(Color.WHITE,18)}
    private fun rounded(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=r*resources.displayMetrics.density}
    private fun lp(top:Int=13)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=(top*resources.displayMetrics.density).toInt()}
    private fun label(parent:LinearLayout,t:String,size:Int,color:Int,bold:Boolean){parent.addView(TextView(this).apply{text=t;textSize=size.toFloat();setTextColor(color);if(bold)setTypeface(null,Typeface.BOLD);gravity=Gravity.RIGHT;setPadding(0,4,0,5)})}
}
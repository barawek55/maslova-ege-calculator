package ru.maslova.egecalc;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
 private static final String[] KEYS={"math","rus","inform","social","chemistry","physics","eng","geo"};
 private static final String[] LABELS={"Математика *","Русский язык *","Информатика","Обществознание","Химия","Физика","Иностранный язык","География"};
 private final EditText[] inputs=new EditText[KEYS.length];
 private LinearLayout screenContent, results;
 private TextView status;
 private Button searchButton;
 private final int accent=Color.parseColor("#A33A4A");
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 private GradientDrawable shape(int color, int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private TextView label(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 private void gap(LinearLayout parent,int h){android.view.View v=new android.view.View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
 @Override public void onCreate(Bundle saved){super.onCreate(saved);
  getWindow().setStatusBarColor(Color.parseColor("#A33A4A")); getWindow().setNavigationBarColor(Color.parseColor("#A33A4A"));
  ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(Color.parseColor("#FFF7F2"));
  screenContent=new LinearLayout(this);screenContent.setOrientation(LinearLayout.VERTICAL);screenContent.setPadding(dp(22),dp(26),dp(22),dp(36));scroll.addView(screenContent);setContentView(scroll);
  TextView overline=label("ТВОЙ ПУТЬ В НТИ УРФУ",13,accent);overline.setTypeface(null,Typeface.BOLD);screenContent.addView(overline);gap(screenContent,12);
  TextView title=label("Мой выбор · ЕГЭ",30,accent);title.setTypeface(null,Typeface.BOLD);screenContent.addView(title);gap(screenContent,8);
  TextView intro=label("Введите баллы от 0 до 100. Русский язык и математика обязательны; остальные предметы можно оставить пустыми.",16,Color.rgb(76,84,95));screenContent.addView(intro);gap(screenContent,20);
  TextView who=label("Маслова Ксения Сергеевна\nТ-433901-НТ",14,accent);screenContent.addView(who);gap(screenContent,22);
  for(int i=0;i<KEYS.length;i++){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(5),dp(8),dp(5));row.setBackground(shape(Color.WHITE,14));
   TextView caption=label(LABELS[i],16,Color.rgb(36,43,53));row.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
   EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setTextSize(18);input.setGravity(Gravity.CENTER);input.setHint("0–100");input.setContentDescription(LABELS[i]);input.setSelectAllOnFocus(true); inputs[i]=input;row.addView(input,new LinearLayout.LayoutParams(dp(96),dp(55)));screenContent.addView(row);gap(screenContent,8);
  }
  gap(screenContent,12);searchButton=new Button(this);searchButton.setText("Найти мой вариант");searchButton.setAllCaps(false);searchButton.setTextSize(17);searchButton.setTextColor(Color.WHITE);searchButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));screenContent.addView(searchButton,new LinearLayout.LayoutParams(-1,dp(54)));
  gap(screenContent,18);status=label("Результаты появятся здесь после запроса.",15,Color.rgb(76,84,95));screenContent.addView(status);gap(screenContent,10);results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);screenContent.addView(results);
  searchButton.setOnClickListener(v -> findPrograms());
 }
 private void findPrograms(){
  JSONObject examResults=new JSONObject(); boolean valid=true; EditText first=null;
  for(int i=0;i<inputs.length;i++){
   String raw=inputs[i].getText().toString().trim();inputs[i].setError(null);
   if(raw.isEmpty() && i<2){inputs[i].setError("Обязательное поле");if(first==null)first=inputs[i];valid=false;continue;}
   int number=0;
   if(!raw.isEmpty()){try { number=Integer.parseInt(raw); if(number<0||number>100)throw new NumberFormatException(); } catch(NumberFormatException e){inputs[i].setError("Введите целое число от 0 до 100");if(first==null)first=inputs[i];valid=false;continue;}}
   try{examResults.put(KEYS[i],number);}catch(Exception e){throw new IllegalStateException(e);}
  }
  if(!valid){if(first!=null)first.requestFocus();return;}
  ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(searchButton.getWindowToken(),0);
  searchButton.setEnabled(false);results.removeAllViews();status.setText("Загружаем направления…");
  new Thread(() -> request(examResults)).start();
 }
 private void request(JSONObject examResults){HttpURLConnection connection=null;
  try{
   connection=(HttpURLConnection)new URL("https://nti.urfu.ru/ege-calc/json").openConnection();connection.setRequestMethod("POST");connection.setConnectTimeout(15000);connection.setReadTimeout(20000);connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json; charset=utf-8");connection.setRequestProperty("Accept","application/json");
   byte[] body=examResults.toString().getBytes(StandardCharsets.UTF_8);connection.setFixedLengthStreamingMode(body.length);try(java.io.OutputStream out=connection.getOutputStream()){out.write(body);}
   int code=connection.getResponseCode();if(code<200||code>=300)throw new java.io.IOException("HTTP "+code);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=connection.getInputStream()){byte[] buffer=new byte[8192];int count;while((count=in.read(buffer))!=-1)bytes.write(buffer,0,count);}
   JSONArray data=new JSONArray(bytes.toString("UTF-8"));java.util.ArrayList<String> names=new java.util.ArrayList<>();
   for(int i=0;i<data.length();i++){JSONObject item=data.getJSONObject(i);String n=item.optString("specialty_name","").trim();if(!n.isEmpty())names.add(n);}
   runOnUiThread(() -> showResults(names));
  }catch(Exception e){runOnUiThread(() -> {if(isFinishing()||isDestroyed())return;searchButton.setEnabled(true);status.setText("Не удалось получить результаты. Проверьте интернет и повторите попытку.");});}
  finally{if(connection!=null)connection.disconnect();}
 }
 private void showResults(java.util.List<String> names){if(isFinishing()||isDestroyed())return;searchButton.setEnabled(true);results.removeAllViews();
  if(names.isEmpty()){status.setText("Подходящих направлений не найдено.");return;}
  status.setText("Подходящие направления: "+names.size());
  for(String name:names){TextView item=label(name,16,Color.rgb(36,43,53));item.setPadding(dp(16),dp(16),dp(16),dp(16));item.setBackground(shape(Color.WHITE,14));results.addView(item,new LinearLayout.LayoutParams(-1,-2));gap(results,8);}
 }
}

# ShwePhoto Pro — ဖုန်းမှာ စမ်းရန် (Yan အတွက်)

## APK ထည့်သွင်းခြင်း

1. GitHub repo ရဲ့ **Actions** tab ကို သွားပါ။
2. အောင်မြင်တဲ့ run ကို နှိပ်ပြီး အောက်ခြေ **Artifacts** မှာ
   `shwephoto-debug-apk` ကို download လုပ်ပါ။
3. Zip ဖြည်ပြီး `app-debug.apk` ကို နှိပ်ထည့်ပါ။
   (ပထမဆုံးအကြိမ်မှာ "Install unknown apps" ခွင့်ပြုရနိုင်ပါတယ်။)

## စမ်းစစ်ရန် စာရင်း

### Home
- [ ] Movie Poster (1920×1080) နှိပ်ရင် workspace ပွင့်လား
- [ ] Custom Size နဲ့ ကိုယ်ကြိုက် အရွယ် ဖန်တီးလို့ ရလား
- [ ] Open Photo နဲ့ ဖုန်းထဲက ပုံကြီး (12MP ကျော်) ဖွင့်ရင် crash မဖြစ်ဘဲ ပွင့်လား
- [ ] ပုံက လှည့်နေရင် (portrait ရိုက်ထားတာ) မှန်မှန်ကန်ကန် တည့်နေလား

### Workspace / Design
- [ ] ဘယ်ဘက် tool bar၊ ruler၊ guide line၊ ညာဘက် panel dock ပါလား
- [ ] Layer ရွေးရင် အပြာရောင် bounding box + handle ပေါ်လား
- [ ] လက်နှစ်ချောင်း pinch နဲ့ zoom ရလား၊ Hand tool နဲ့ ရွှေ့လို့ ရလား

### Layers
- [ ] Paint layer အသစ် (+)၊ Image layer၊ Text layer ထည့်လို့ ရလား
- [ ] Eye နှိပ်ရင် layer ဖျောက်/ပြ ဖြစ်လား
- [ ] Opacity / Fill slider အလုပ်လုပ်လား
- [ ] Blend Mode (Multiply / Screen / Overlay) ပြောင်းရင် ပုံပြောင်းလား
- [ ] Duplicate / Delete / Up / Down / Rename / Lock အလုပ်လုပ်လား

### Tools
- [ ] Brush နဲ့ ဆေးဆွဲလို့ ရလား (size / အရောင် ပြောင်းကြည့်ပါ)
- [ ] Eraser နဲ့ ဖျက်လို့ ရလား
- [ ] Move tool နဲ့ layer ဆွဲရွှေ့လို့ ရလား
- [ ] Eyedropper နဲ့ canvas အရောင် ယူလို့ ရလား
- [ ] Marquee ရွေးပြီး Fill / Delete လုပ်လို့ ရလား
- [ ] Crop ratio ရွေး၊ ဧရိယာဆွဲ၊ Apply Crop လုပ်လို့ ရလား
- [ ] Gradient Apply လုပ်လို့ ရလား
- [ ] Type: မြန်မာစာ ရိုက်ထည့်၊ serif/bold/အရောင်/အရွယ် ပြောင်းလို့ ရလား
- [ ] Lasso / Clone Stamp နှိပ်ရင် "Phase 2" လို့ ပြလား (အလုပ်လုပ်သလို ဟန်မဆောင်ရပါ)

### Adjustments
- [ ] Histogram ပေါ်လား
- [ ] Exposure / Contrast / Saturation slider ဆွဲရင် ပုံပြောင်းလား
- [ ] Film preset (Cinema / B&W / Vivid) အလုပ်လုပ်လား
- [ ] Curves အစက် ဆွဲပြီး Apply Curves လုပ်လို့ ရလား

### Undo / Save / Export
- [ ] Undo / Redo အလုပ်လုပ်လား (ဆေးဆွဲချက် ပြန်ဖျက်ကြည့်ပါ)
- [ ] Back ထွက်ပြီး Home မှာ Recent Files ထဲ project ပေါ်လား၊ ပြန်ဖွင့်လို့ ရလား
- [ ] Export PNG → Gallery ရဲ့ `Pictures/ShwePhotoPro` ထဲ ရောက်လား
- [ ] Background layer ဖျောက်ပြီး PNG export ရင် transparent ဖြစ်လား
- [ ] JPG export + Share အလုပ်လုပ်လား

## ပြဿနာ တွေ့ရင်

ဘယ် screen မှာ၊ ဘာနှိပ်လိုက်လို့ ဘာဖြစ်သွားတယ်ဆိုတာ screenshot နဲ့တကွ
ပြောပြပေးပါ Yan။ Phase 2 မစခင် Phase 1 ကို အရင် တည်ငြိမ်အောင် ပြင်ပါမယ်။

## Phase 2 စမ်းရန်
- [ ] Layer Mask ထည့် → Brush အမည်း ဆေးရင် ဖျောက်၊ အဖြူ ဆေးရင် ပြန်ပြ
- [ ] Lasso ဆွဲရွေး / Magic Wand နှိပ် / Quick Select ဆွဲ → Fill/Delete/Copy to Layer
- [ ] Feather / Invert / Select All / None အလုပ်လုပ်လား
- [ ] Clone Stamp: Set Source → ဆွဲကြည့်; Healing mode ပြောင်းကြည့်
- [ ] Transform rotate/scale/flip, Properties numeric X/Y/rotation/scale
- [ ] Warp bulge/twist Apply, Liquify ဆွဲ push, Perspective Apply (Properties)
- [ ] Adjustment layer ထည့် → slider ဆွဲရင် အောက်က ပုံအားလုံး ပြောင်းလား
- [ ] fx: shadow/stroke/glow ဖွင့်၊ size/opacity/colour ချိန်
- [ ] Shape tool ဆွဲထည့် (rect/ellipse/star/line)
- [ ] Group လုပ်၊ collapse/expand၊ group eye ပိတ်၊ Link လုပ်ပြီး Move
- [ ] Channels tab R/G/B preview, Paths save/load
- [ ] History panel အဆင့်နှိပ် jump, Batch Export (PNG+JPG / 3 sizes)

## Phase 3 စမ်းရန်
- [ ] Background Remover: နောက်ခံရိုးရှင်းတဲ့ပုံ နောက်ခံနှိပ် → transparent ဖြစ်
- [ ] Erase Edge / Restore brush နဲ့ အစွန်းပြင်
- [ ] Templates ၅ မျိုး ဖွင့်၊ စာသား/layer ပြင်
- [ ] Export PSD → Downloads/ShwePhotoPro မှာ .psd ပေါ်
- [ ] အဲဒီ PSD ကို Home > Open PSD နဲ့ ပြန်ဖွင့် → layer တွေ ပြန်ပေါ်
- [ ] DNG/RAW file ဖွင့်ကြည့် (ဖုန်းထောက်ပံ့မှ)
- [ ] S Pen ရှိရင် ဖိအားအလိုက် brush ပြောင်းလား
- [ ] Project save → Home ပြန် → Recent က ပြန်ဖွင့် (mask/fx/group ပါ ကျန်)

## v0.3.0 ပြန်စမ်းရန် (Yan video bug များ)
- [ ] Top bar က status bar (နာရီ/battery) နဲ့ မထပ်တော့ဘူးလား၊ "Movie Poster" ခေါင်းစဉ် အပြည့်ပေါ်လား
- [ ] Zoom/pan လုပ်ရင် ပုံက ဘယ် tool bar / ညာ dock ပေါ် မကျော်တော့ဘူးလား
- [ ] Options bar ညာဘက် "Opacity" မပြတ်ဘဲ scroll လုပ်လို့ ရလား၊ › မြှား ပေါ်လား
- [ ] Slider တွေ သေးသေးသွယ်သွယ် professional ပုံစံ ဖြစ်လား (Brush/Opacity/Adjustments)
- [ ] Status bar စာသား မထပ်ဘူးလား၊ Fit / 100% နှိပ်လို့ ရလား
- [ ] Layer list scroll လုပ်ရင် စာသား ghost/overlap မဖြစ်တော့ဘူးလား
- [ ] Layer နှိပ်/scroll လုပ်ရုံနဲ့ Rename dialog မပွင့်တော့ဘူးလား (Rename ခလုတ်နဲ့ပဲ ပွင့်ရမယ်)
- [ ] Histogram သေးသေးစိပ်စိပ် မှန်မှန် ပေါ်လား၊ centre guide line default မပေါ်ဘူးလား
- [ ] Move tool ဆွဲရင် zoom မပြောင်းဘဲ layer ချောချော ရွှေ့လား၊ အလယ်ရောက်ရင် snap guide ပေါ်လား
- [ ] Brush ဆွဲရင် smooth ဖြစ်လား၊ cursor ring ပေါ်လား၊ lag နည်းသွားလား
- [ ] Pinch zoom/pan ချောလား၊ လက်တစ်ချောင်း လွှတ်လိုက်ရင် ပုံ မခုန်ဘူးလား
- [ ] Bottom panel drag handle ဆွဲပြီး collapse/half/full လုပ်လို့ ရလား၊ canvas ကြီးလာလား
- [ ] Tool bar အောက်ခြေ FG/BG အရောင် swatch ပေါ်လား၊ နှိပ်ရင် Colour Picker ပွင့်လား၊ swap ရလား
- [ ] Selection လုပ်ထားရင် "Selection active" chip + Deselect ပေါ်လား
- [ ] Export dialog layout မခုန်ဘူးလား၊ မြန်မာစာ မပြတ်ဘူးလား
- [ ] Home Recent Files မှာ project thumbnail အစစ် ပေါ်လား
- [ ] Warp / Background Remover လုပ်ရင် busy indicator ပေါ်ပြီး app မထစ်ဘူးလား


## v0.4.0 စမ်းရန် (tool bar သိမ်း/ထုတ် · Preview · Select/Unselect)

### Tool bar သိမ်း/ထုတ်
- [ ] Canvas ဘယ်အစွန်းက မြှား (‹) ခလုတ် နှိပ်ရင် tool bar သိမ်းသွားပြီး canvas ကျယ်လာလား
- [ ] သိမ်းထားတုန်း မြှား (›) ပြန်နှိပ် (ဒါမှမဟုတ် ညာဘက် swipe) ရင် tool bar ပြန်ပေါ်လား
- [ ] ညာဘက် dock လည်း အတူတူ သိမ်း/ထုတ် ရလား
- [ ] Tool icon ကို ကြာကြာဖိရင် tool အမည် ပေါ်လား

### Preview သီးသန့်
- [ ] အပေါ်ဘားက ⛶ ခလုတ် နှိပ်ရင် ပုံပဲ အပြည့်ပေါ်ပြီး ခလုတ်တွေ အကုန် ပျောက်လား
- [ ] Pinch zoom / ဆွဲရွှေ့ ရလား၊ တစ်ချက်နှိပ်ရင် X ခလုတ် ဖျောက်/ပြ ဖြစ်လား
- [ ] နှစ်ချက်နှိပ်ရင် Fit ↔ 100% ပြောင်းလား
- [ ] Checker ခလုတ်နဲ့ transparent နောက်ခံ ကြည့်လို့ ရလား
- [ ] ဖုန်း Back နှိပ်ရင် Preview ကပဲ ထွက်ပြီး Editor မှာ ဆက်ရှိလား (app မပိတ်ရ)

### Layer ရွေး / ရွေးဖြုတ် (အရေးကြီး)
- [ ] Layers မှာ layer တစ်ခုချင်း နှိပ်ရင် အဲဒီ layer ပဲ ရွေးပြီး အပြာရောင် ✓ ပေါ်လား
- [ ] Layer တစ်ခု ပြင်ပြီးနောက် အခြား layer ကို နှိပ်ရင် ချက်ချင်း ပြောင်းရွေးလို့ ရလား
- [ ] ရွေးထားတဲ့ layer ရဲ့ ✓ ကို နှိပ်ရင် ရွေးဖြုတ်လား
- [ ] Layers အပေါ်က "✕ Deselect" ခလုတ်နဲ့ ရွေးဖြုတ်လို့ ရလား
- [ ] Canvas အောက်ခြေ chip (✓ layer အမည်) မှာ ✕ နှိပ်ရင် ရွေးဖြုတ်လား
- [ ] Canvas အပြင် (ပုံအပြင် အမှောင်နေရာ) နှိပ်ရင် ရွေးဖြုတ်လား
- [ ] ရွေးဖြုတ်ထားတုန်း Brush ဆွဲရင် "Layer ရွေးမထားပါ" လို့ မြန်မာလို ပြောလား (တိတ်တိတ် မနေရ)
- [ ] Mask Edit ဖွင့်ထားပြီး အခြား layer ရွေးရင် Mask Edit အလိုအလျောက် ပိတ်လား

### Tool အဆင့်မြှင့်မှုများ
- [ ] Move tool + Auto-select ဖွင့်ထား: ပုံပေါ် နှိပ်ရင် အဲဒီ layer ရွေးလား၊ Nudge မြှားတွေနဲ့ 1px/10px ရွှေ့လို့ ရလား
- [ ] Brush Smooth slider ချိန်ရင် stroke ပိုချောလား၊ [ − / + ] နဲ့ size ပြောင်းလို့ ရလား
- [ ] Selection လုပ်ရင် အောက်မှာ Fill/Delete/Copy/Invert/Deselect floating bar ပေါ်လား
- [ ] Crop ဆွဲရင် ✓ Apply / ✕ Cancel bar ပေါ်လား၊ Cancel နှိပ်ရင် ပယ်ဖျက်လား
- [ ] Transform rotate/scale လုပ်ပြီး ✕ Cancel နှိပ်ရင် မူလအတိုင်း ပြန်ဖြစ်လား
- [ ] Text align Left/Centre/Right + line spacing ပြောင်းလို့ ရလား
- [ ] Zoom tool: နှိပ်တဲ့နေရာ centre ဖြစ်ပြီး zoom in လား၊ ကြာကြာဖိရင် zoom out လား
- [ ] Eyedropper ဖိဆွဲရင် အရောင် တိုက်ရိုက်ပြောင်းပြီး hex ပေါ်လား

### Bug ပြန်စစ်
- [ ] Lasso ဆွဲရွေးပြီး Fill/Delete/Copy အလုပ်လုပ်လား
- [ ] Group ဖျက်ရင် အထဲက layer တွေ မပျောက်ဘဲ ကျန်လား
- [ ] Layer duplicate လုပ်ရင် မူရင်း အပေါ်တည့်တည့်မှာ ပေါ်လား
- [ ] Back နှိပ်ရင်: Mask Edit → ပိတ်၊ Selection → ဖြုတ်၊ နောက်မှ Home ပြန်လား
- [ ] App ကို task list ကနေ ပိတ်ပြီး ပြန်ဖွင့်ရင် project ပြန်ပေါ်လား (Recent ထဲမှာ)

## v0.5.0 စမ်းရန် (UI ရိုးရှင်း + bug ပြင်)

- [ ] Editor ဖွင့်တာနဲ့ tool bar + canvas + Layers panel တန်းပေါ်လား (blank မဖြစ်ရ)
- [ ] Options bar scroll မလုပ်ရဘဲ tool တစ်ခုကို တစ်တန်းပဲ ပေါ်လား၊ "More ▾" နှိပ်မှ နောက်တစ်တန်း ပေါ်လား
- [ ] အပေါ် မျက်လုံး (View) ခလုတ်ထဲမှာ Rulers / Guides / Grid ဖွင့်/ပိတ် ရလား
- [ ] Selection လုပ်ရင် အောက်ခြေ action bar တစ်ခုပဲ ပေါ်ပြီး "Selection ✕" နဲ့ ဖြုတ်ရလား
- [ ] Layer ရွေးရင် Layers header မှာ "Layer ✕" ပေါ်ပြီး ဖြုတ်ရလား၊ panel မခုန်ဘူးလား
- [ ] Layers panel: Blend+Opacity တစ်တန်း၊ ▾ နှိပ်မှ Fill ပေါ်၊ footer icon တစ်တန်း (icon ကြာကြာဖိရင် အမည် ပေါ်)
- [ ] + ခလုတ်ထဲမှာ Paint / Image / Text / Adjustment layer ထည့်ရလား
- [ ] ဘေး မြှားခလုတ် နှိပ်ရင် tool bar/dock သိမ်း/ထုတ် ချောချောဖြစ်လား၊ canvas မပျောက်ဘူးလား
- [ ] Brush default အမည်း ဖြစ်ပြီး အဖြူ canvas ပေါ် မြင်ရလား
- [ ] Locked Background ကို Move နဲ့ နှိပ်ရင် message ထပ်ခါထပ်ခါ မပေါ်ဘူးလား
- [ ] Lasso ဆွဲရင် document အပြင် မထွက်ဘဲ selection outline ရှင်းရှင်း မြင်ရလား
- [ ] Home scroll လုပ်ရင် စာသားတွေ မထပ်ဘူးလား၊ version v0.5.0 ပြလား

## v0.5.1 စမ်းရန် (layer ရွှေ့ခြင်း နှစ်မျိုး)

- [ ] Layers panel မှာ layer row ညာဘက်က ≡ ကို ဖိကြာကြာပြီး (long-press) အပေါ်/အောက် ဆွဲရင် row လိုက်ရွှေ့ပြီး အခြား row တွေ နေရာလဲလား၊ လွှတ်ရင် အစဉ်အသစ် ကျန်လား
- [ ] အစဉ်ပြောင်းပြီးရင် ပုံပေါ်မှာ အပေါ်ဆုံး layer က panel အပေါ်ဆုံး row နဲ့ ကိုက်လား (export မှာပါ)
- [ ] Drag တစ်ခါဆွဲရင် Undo တစ်ချက်နဲ့ အစဉ်အဟောင်း ပြန်ရလား၊ Redo ပြန်ရလား
- [ ] Group ကို ≡ ဆွဲရင် အထဲက layer တွေပါ အတူ လိုက်ရွှေ့လား
- [ ] Group ထဲက layer ကို အပြင်ဘက် ဆွဲထုတ်ရင် group ကနေ ထွက်သွားလား၊ အခြား layer ကို group ထဲ ဆွဲသွင်းရင် ဝင်သွားလား
- [ ] Lock ချထားတဲ့ layer (Background) ကို ဆွဲရင် မရွှေ့ဘဲ မြန်မာလို hint တစ်ခါပဲ ပေါ်လား၊ lock ဖွင့်ပြီးရင် ရွှေ့ရလား
- [ ] ↑ ↓ ခလုတ်တွေနဲ့လည်း အစဉ်ပြောင်းရလား (group ဆိုရင် အတူလိုက်)
- [ ] Layer ရွေးထားပြီး Paint/Text/Image layer အသစ် ထည့်ရင် ရွေးထားတဲ့ layer အပေါ်တည့်တည့်မှာ ပေါ်လား
- [ ] Move tool နဲ့ image/paint/text/shape layer အမျိုးမျိုး ဆွဲရွှေ့ရလား၊ အလယ်ရောက်ရင် snap guide ပေါ်လား
- [ ] Group ရွေးပြီး Move ဆွဲရင် အထဲက layer အားလုံး အတူရွှေ့လား၊ bounding box က group အရွယ်အတိုင်း မှန်လား
- [ ] Linked layer တွေ အတူရွှေ့လား၊ Adjustment layer (mask ရှိ) ရွှေ့ရင် mask လိုက်ရွှေ့လား
- [ ] Layer ကို canvas အပြင် အကုန်ဆွဲထုတ်လို့ မရဘဲ အနည်းဆုံး နည်းနည်း ကျန်နေလား၊ Properties မှာ "Canvas ထဲ ပြန်သွင်း" နဲ့ ပြန်သွင်းရလား
- [ ] Move options က Centre ခလုတ်၊ Properties က Centre/Nudge/X-Y နဲ့ group/linked ပါ အတူရွှေ့လား
- [ ] အစဉ်ပြောင်းပြီး project သိမ်း၊ ပြန်ဖွင့်ရင် အစဉ်အတိုင်း ပြန်ပေါ်လား
- [ ] Version v0.5.1 ပြလား

## v0.6.0 Smoothness စမ်းရန်

- [ ] Pinch zoom/pan — လက်ချောင်းအောက်က ပုံ မရွေ့ဘဲ zoom ဖြစ်လား၊
      လက်လွှတ်ပြီး ပြန် pinch လုပ်ရင် ပုံ ခုန်မသွားဘူးလား
- [ ] Brush အရှည်ကြီး ဆွဲ — လက်နောက် နောက်မကျဘဲ လိုက်လာလား၊
      stroke အစ�ှာ တစ်ချက် ရပ်မသွားဘူးလား
- [ ] Layer 20 ခု ထည့်ပြီး Layers panel scroll + ≡ ဖိဆွဲ reorder — ချောလား
- [ ] Opacity / Adjust slider ဆွဲ — ပုံ ချက်ချင်း လိုက်ပြောင်းပြီး
      လွှတ်လိုက်တဲ့ တန်ဖိုး အတိအကျ ကျန်လား
- [ ] Layer ရွေး/ဖြုတ်၊ lock၊ rename — canvas မလေးဘဲ ချက်ချင်း တုံ့ပြန်လား
- [ ] Selection လုပ်ပြီး Brush ဆွဲ — selection အတွင်းမှာပဲ ဆေးဝင်လား
- [ ] Layer ဖျောက်ထား/lock ချပြီး ဆေးဆွဲကြည့် — မြန်မာလို သတိပေးလား
- [ ] Export Batch Poster+Thumb+Square — ပုံ မဆွဲဆန့်ဘဲ အချိုးမှန်လား

// Mobile fork: Turkish interface support for the ZEI panel. Strings are translated in the shadow DOM after
// rendering, so every page and dialog is covered without changing the bot logic. The player can choose
// Automatic (device), Türkçe or English in Settings -> Language / Dil; the choice is stored globally.
const I18N = {
  lang: 'auto',
  root: null,
  observer: null,
  busy: false,
  cache: new Map(),
  pending: [],
  raf: 0,
  tr: {
    // Navigation and main controls
    'Auto': 'Otomatik', 'Setup': 'Kurulum', 'Map': 'Harita', 'Combat': 'Savaş', 'Party': 'Parti',
    'Loot': 'Toplama', 'Items': 'Eşyalar', 'Supplies': 'İhtiyaçlar', 'Town': 'Kasaba', 'Quest': 'Görev',
    'Stall': 'Tezgah', 'Alchemy': 'Simya', 'Trade': 'Ticaret', 'Wardrobe': 'Görünüm', 'Settings': 'Ayarlar',
    'Start': 'Başlat', 'Stop': 'Durdur', 'Stop all': 'Tümünü Durdur', 'Return & hunt': 'Dön ve Avlan',
    'Session': 'Oturum', 'No Render': 'Çizimi Durdur', 'Render': 'Çizimi Aç',
    'Auto hunt': 'Otomatik Avlan', 'Save spot & hunt': 'Noktayı Kaydet ve Avlan', 'In progress': 'Sürüyor',
    'Ready to hunt': 'Avlanmaya Hazır', 'Recovery': 'Kurtarma', 'Setup': 'Kurulum',
    'Resume on character entry': 'Karakter Girince Devam Et',
    'Retry temporary stops after 2 min': 'Geçici Durmaları 2 Dk Sonra Yeniden Dene',
    'Recover when stuck': 'Takılınca Kurtar',
    'Stop all cancels pending starts. Death and supply rules stay as configured.': 'Tümünü Durdur bekleyen başlatmaları iptal eder. Ölüm ve ikmal kuralları ayarlı şekilde kalır.',
    // Buttons and common labels
    'Add': 'Ekle', 'Remove': 'Kaldır', 'Change': 'Değiştir', 'Refresh': 'Yenile', 'Hunt': 'Avlan',
    'Confirm': 'Onayla', 'Cancel': 'İptal', 'Apply': 'Uygula', 'Copy': 'Kopyala', 'Close': 'Kapat',
    'Up': 'Yukarı', 'Down': 'Aşağı', 'Save': 'Kaydet', 'Delete': 'Sil', 'Reset': 'Sıfırla',
    'Reset all settings': 'Tüm Ayarları Sıfırla', 'Press again to reset everything': 'Her Şeyi Sıfırlamak İçin Tekrar Bas',
    'Turn off': 'Kapat', 'Turn on': 'Aç', 'Apply import': 'İçe Aktarmayı Uygula', 'Preview import': 'İçe Aktarmayı Önizle',
    'Undo': 'Geri Al', 'Undo last change': 'Son Değişikliği Geri Al', 'Undo last import': 'Son İçe Aktarmayı Geri Al',
    'Re-scan': 'Yeniden Tara', 'Fix the next thing': 'Sıradaki Eksiği Düzelt', 'Wait': 'Bekle',
    'OK': 'Tamam', 'Back': 'Geri', 'Next': 'İleri', 'Previous': 'Önceki', 'Search': 'Ara',
    'Buy': 'Satın Al', 'Sell': 'Sat', 'Use': 'Kullan', 'Select': 'Seç', 'Untick': 'Kaldır',
    // Stat points / Auto HP / MP
    'Stat points': 'Stat Puanları', 'Auto stat points off.': 'Otomatik stat puanları kapalı.',
    'Spend stat points automatically': 'Stat puanlarını otomatik harca',
    'Strength share': 'Güç Oranı', 'Intelligence share': 'Zeka Oranı',
    'Keep this many points unspent': 'Bu kadar puanı harcamadan tut',
    'Auto HP / MP': 'Otomatik HP / MP', 'HP': 'HP', 'MP': 'MP',
    'Confirm HP': 'HP Onayla', 'Confirm MP': 'MP Onayla',
    'Choose where unspent stat points go: HP raises Strength, MP raises Intelligence. Pick one and confirm to turn it on.':
      'Harcanmamış stat puanlarının nereye gideceğini seç: HP Güç\'ü, MP Zeka\'yı artırır. Birini seç ve açmak için onayla.',
    'On: every point goes to HP (Strength).': 'Açık: tüm puanlar HP (Güç) tarafına gider.',
    'On: every point goes to MP (Intelligence).': 'Açık: tüm puanlar MP (Zeka) tarafına gider.',
    'Off.': 'Kapalı.',
    'Auto mastery and skills': 'Otomatik ustalık ve beceriler',
    'Raise selected masteries automatically': 'Seçili ustalıkları otomatik yükselt',
    'Raise my weapon mastery, learn its skills and use them': 'Silah ustalığımı yükselt, becerilerini öğren ve kullan',
    'Zero-setup leveling': 'Sıfır Kurulumlu Seviye Atlama', 'Level up by itself': 'Kendi kendine seviye atlasın',
    'Pick hunting spots for my level': 'Seviyeme göre av noktaları seç',
    'Buy better gear from the town merchants': 'Kasaba tüccarlarından daha iyi ekipman al',
    'Also buy earrings, necklaces and rings': 'Küpe, kolye ve yüzük de al',
    'Sell the replaced piece back': 'Değiştirilen parçayı geri sat',
    'Character build': 'Karakter Yapısı', 'Always keep this much gold': 'Bu kadar altını her zaman tut',
    // Settings
    'Language / Dil': 'Dil', 'Interface language': 'Arayüz Dili',
    'Automatic (device)': 'Otomatik (cihaz)', 'English': 'English', 'Türkçe': 'Türkçe',
    'Changes the text of the ZEI panel. Game messages from the server stay as they are.':
      'ZEI panelinin metnini değiştirir. Sunucudan gelen oyun mesajları olduğu gibi kalır.',
    'Session stats': 'Oturum İstatistikleri', 'Checklist': 'Kontrol Listesi',
    'Ready to hunt?': 'Avlanmaya hazır mısın?', 'Starter settings': 'Başlangıç Ayarları',
    'Hunting area': 'Av Bölgesi', 'Hunt radius (m)': 'Av Yarıçapı (m)',
    'Switch the hunting spot by level': 'Seviyeye göre av noktasını değiştir',
    'Stay within (m)': 'Bu mesafe içinde kal (m)', 'Follow': 'Takip Et',
    'Follow a party member': 'Bir parti üyesini takip et',
    'Follow a party member while hunting': 'Avlanırken bir parti üyesini takip et',
    'Lure': 'Çekme', 'Lure instead of hunting': 'Avlanmak yerine çek', 'Area taunt': 'Alan Kışkırtması',
    'Single-target taunt': 'Tek Hedef Kışkırtması', 'Search radius at a point (m)': 'Bir noktadaki arama yarıçapı (m)',
    'Pause length (s)': 'Duraklama Süresi (sn)', 'Hold at the spot (s)': 'Noktada Bekleme (sn)',
    'Delay between attempts (ms)': 'Denemeler Arası Gecikme (ms)', 'Maximum attempts': 'En Fazla Deneme',
    'Buff weapon sets': 'Buff Silah Setleri', 'Weapon / shield glow (+)': 'Silah / kalkan parlaması (+)',
    'Hide avatars': 'Avatarları gizle', 'Appearance studio': 'Görünüm Stüdyosu', 'Wear outfit': 'Kıyafeti giy',
    'Random outfit': 'Rastgele kıyafet', 'Enable wardrobe': 'Gardırobu aç', 'Saved outfits': 'Kayıtlı kıyafetler',
    'Outfit': 'Kıyafet', 'Real look': 'Gerçek görünüm', 'Hide slot': 'Yuvayı gizle',
    'Auto trade': 'Otomatik ticaret', 'Start trading': 'Ticareti başlat', 'Stop trading': 'Ticareti durdur',
    'Start queue': 'Kuyruğu başlat', 'Stop stall': 'Tezgahı durdur', 'Open stall': 'Tezgahı aç',
    'List the stall on the stall network': 'Tezgahı tezgah ağında listele',
    'Alchemy queue': 'Simya Kuyruğu', 'Catalogue': 'Katalog', 'Results': 'Sonuçlar',
    'Close when everything is sold': 'Her şey satılınca kapat', 'Goals': 'Hedefler',
    'Stop pulling at this many monsters in the training area (0 =': 'Eğitim alanında bu kadar yaratıkta çekmeyi durdur (0 =',
    'Stop when this many other players are within 30 m (0 = off)': '30 m içinde bu kadar başka oyuncu olunca durdur (0 = kapalı)',
    // Status words and common phrases
    'Waiting for game…': 'Oyun bekleniyor…', 'Waiting for game...': 'Oyun bekleniyor...', 'No character': 'Karakter yok',
    'Not in world': 'Oyunda değil', 'Idle': 'Boşta', 'Running': 'Çalışıyor', 'Paused': 'Duraklatıldı',
    'Botting': 'Bot aktif', 'Hunting': 'Avlanıyor', 'Town trip': 'Kasaba turu', 'Returning': 'Dönüyor',
    'Shopping': 'Alışveriş', 'Dead': 'Ölü', 'Error': 'Hata', 'Stopped': 'Durduruldu', 'Needs you': 'İlgi Gerekiyor',
    'Press F8 to start': 'Başlamak için F8\'e bas', 'No spot saved': 'Kayıtlı av noktası yok',
    'another region': 'başka bölge', 'not saved': 'kayıtlı değil', 'In progress': 'Sürüyor',
    'Waiting for character data.': 'Karakter verisi bekleniyor.', 'Auto mastery off.': 'Otomatik ustalık kapalı.',
    'Level up by itself': 'Kendi kendine seviye atla', 'Hunt area': 'Av Alanı', 'Skills': 'Beceriler',
    'Buffs & imbue': 'Bufflar ve Aşı', 'Normal': 'Normal', 'Champion': 'Şampiyon', 'Giant': 'Dev',
    'Elite': 'Elit', 'Unique': 'Eşsiz', 'Attack rotation': 'Saldırı Rotasyonu', 'Filter items': 'Eşyaları Filtrele',
    'Item group': 'Eşya Grubu', 'All items': 'Tüm eşyalar', 'Race': 'Irk', 'Any': 'Herhangi', 'Gender': 'Cinsiyet',
    'Stop after this many': 'Bu kadar sonra durdur', 'Allow': 'İzin ver', 'Blocked': 'Engelli',
  },
  phrases: [
    [/^Remove point /, 'Noktayı Kaldır '], [/^Remove /, 'Kaldır '], [/^Buy /, 'Satın Al '], [/^Use /, 'Kullan '],
    [/^Save /, 'Kaydet '], [/^Keep /, 'Tut '], [/^Gear for /, 'Şunun için ekipman: '], [/^Skins for /, 'Şunun için görünümler: '],
    [/^Point /, 'Nokta '], [/^Custom /, 'Özel '], [/^From level /, 'Şu seviyeden itibaren: '],
    [/^Pick always\b/, 'Her zaman al'], [/^Pick never\b/, 'Asla alma'], [/^Pick all shown\b/, 'Gösterilenlerin tümünü seç'],
    [/^(\d+) of (\d+) ready\. Press F8 to start\.$/, '$1 / $2 hazır. Başlamak için F8\'e bas.'],
    [/^(\d+) of (\d+) ready\. Good to go; the rest is optional\.$/, '$1 / $2 hazır. Devam edebilirsin; gerisi isteğe bağlı.'],
    [/^(\d+) of (\d+) ready\. Fix the red items first\.$/, '$1 / $2 hazır. Önce kırmızı maddeleri düzelt.'],
    [/No character/g, 'Karakter yok'], [/signed-out/g, 'oturum kapalı'], [/Hunting spot:/g, 'Av noktası:'],
    [/\bPotions\b/g, 'İksirler'], [/\bPickups\b/g, 'Toplanan'], [/\bnot saved\b/g, 'kayıtlı değil'],
    [/^Auto hunt stopped/, 'Otomatik avlanma durdu'],
    [/^Auto hunt:/, 'Otomatik avlanma:'],
    [/^Hunting spot:/, 'Av noktası:'],
    [/\bm away\b/g, 'm uzakta'],
    [/ stat points\b/g, ' stat puanı'],
    [/Stat points are not known yet\./, 'Stat puanları henüz bilinmiyor.'],
    [/No stat points to spend\./, 'Harcanacak stat puanı yok.'],
    [/points? left/, 'puan kaldı'],
    [/Waiting for a living character\./, 'Canlı bir karakter bekleniyor.'],
    [/Waiting for character data\./, 'Karakter verisi bekleniyor.'],
  ],
  addTranslations(map) {
    Object.assign(this.tr, map || {});
    this.cache.clear();
  },
  load() {
    try { this.lang = Store.get('uiLang', 'auto') || 'auto'; } catch (_) { this.lang = 'auto'; }
    return this;
  },
  active() {
    if (this.lang === 'tr') return true;
    if (this.lang === 'en') return false;
    const language = String(W.navigator?.language || W.navigator?.languages?.[0] || 'en').toLowerCase();
    return language.startsWith('tr');
  },
  set(lang) {
    this.lang = ['auto', 'tr', 'en'].includes(lang) ? lang : 'auto';
    this.cache.clear();
    try { Store.set('uiLang', this.lang); } catch (_) {}
  },
  // Translate one string; exact matches first, then the phrase rules for status lines with numbers in them.
  t(text) {
    if (!this.active() || typeof text !== 'string' || !text) return text;
    if (this.cache.has(text)) return this.cache.get(text);
    const lead = text.match(/^\s*/)[0], trail = text.match(/\s*$/)[0], core = text.trim();
    if (!core) return text;
    let out = this.tr[core] ?? core;
    if (out === core) {
      for (const [pattern, replacement] of this.phrases) {
        if (pattern.test(out)) { out = out.replace(pattern, replacement); break; }
      }
    }
    const result = out === core ? text : lead + out + trail;
    if (this.cache.size > 4000) this.cache.clear();
    this.cache.set(text, result);
    return result;
  },
  skip(node) {
    const parent = node.parentElement;
    return !!parent && /^(SCRIPT|STYLE|TEXTAREA|CODE|PRE)$/.test(parent.tagName);
  },
  walk(root) {
    if (!root || !this.active()) return;
    const doc = W.document;
    const walker = doc.createTreeWalker(root, 4, null);
    const nodes = [];
    let node;
    while ((node = walker.nextNode())) nodes.push(node);
    this.busy = true;
    try {
      for (const n of nodes) {
        if (this.skip(n)) continue;
        const next = this.t(n.nodeValue);
        if (next !== n.nodeValue) n.nodeValue = next;
      }
    } finally {
      this.busy = false;
    }
  },
  observe(root) {
    this.root = root;
    if (!this.active()) return;
    this.walk(root);
    if (this.observer) this.observer.disconnect();
    const Observer = W.MutationObserver || MutationObserver;
    if (!Observer) return;
    this.pending = [];
    this.observer = new Observer(mutations => this.schedule(mutations));
    this.observer.observe(root, { childList: true, subtree: true, characterData: true });
  },
  // Batch mutations into one pass per animation frame instead of translating every characterData write.
  schedule(mutations) {
    for (const m of mutations) this.pending.push(m);
    if (this.raf) return;
    const run = () => { this.raf = 0; const list = this.pending; this.pending = []; this.process(list); };
    this.raf = (W.requestAnimationFrame ? W.requestAnimationFrame(run) : setTimeout(run, 16));
  },
  process(mutations) {
    if (this.busy) return;
    for (const m of mutations) {
      if (m.type === 'characterData') {
        const next = this.t(m.target.nodeValue);
        if (next !== m.target.nodeValue) { this.busy = true; m.target.nodeValue = next; this.busy = false; }
      } else {
        for (const added of m.addedNodes) {
          if (added.nodeType === 3) {
            const next = this.t(added.nodeValue);
            if (next !== added.nodeValue) { this.busy = true; added.nodeValue = next; this.busy = false; }
          } else if (added.nodeType === 1) this.walk(added);
        }
      }
    }
  },
  refresh() {
    if (!this.root) return;
    this.walk(this.root);
  },
};
I18N.load();

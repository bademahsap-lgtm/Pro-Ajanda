const SETTINGS_KEY = 'app_user_settings_v1';
const WEATHER_CACHE_KEY = 'cache_weather_v1';
const FX_CACHE_KEY = 'cache_fx_try_v1';
const DEFAULT_CITY = 'Bursa';
const DEFAULT_COORDS = { latitude: 40.1885, longitude: 29.061, name: 'Bursa' };

function getPreferencesPlugin() {
  return window.Capacitor?.Plugins?.Preferences || null;
}

async function storageGet(key) {
  const prefs = getPreferencesPlugin();
  if (prefs) {
    const { value } = await prefs.get({ key });
    return value;
  }
  return localStorage.getItem(key);
}

async function storageSet(key, value) {
  const prefs = getPreferencesPlugin();
  if (prefs) {
    await prefs.set({ key, value });
    return;
  }
  localStorage.setItem(key, value);
}

export async function getConfiguredCity() {
  try {
    const raw = await storageGet(SETTINGS_KEY);
    const parsed = raw ? JSON.parse(raw) : {};
    const city = (parsed.city || '').trim();
    return city || DEFAULT_CITY;
  } catch {
    return DEFAULT_CITY;
  }
}

async function geocodeCity(city) {
  const url = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(city)}&count=1&language=tr&format=json`;
  const res = await fetch(url);
  if (!res.ok) throw new Error('Geocoding isteği başarısız.');
  const data = await res.json();
  const hit = data?.results?.[0];
  if (!hit) return DEFAULT_COORDS;
  return {
    latitude: hit.latitude,
    longitude: hit.longitude,
    name: hit.name || city
  };
}

export async function fetchWeatherForCity(cityOverride) {
  const city = (cityOverride || (await getConfiguredCity())).trim() || DEFAULT_CITY;
  const cacheKey = `${WEATHER_CACHE_KEY}:${city.toLowerCase()}`;

  try {
    const loc = await geocodeCity(city);
    const url =
      `https://api.open-meteo.com/v1/forecast` +
      `?latitude=${loc.latitude}&longitude=${loc.longitude}` +
      `&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto`;

    const res = await fetch(url);
    if (!res.ok) throw new Error('Hava durumu isteği başarısız.');
    const json = await res.json();

    const payload = {
      city: loc.name,
      temperature: json.current?.temperature_2m ?? null,
      feelsLike: json.current?.apparent_temperature ?? null,
      weatherCode: json.current?.weather_code ?? null,
      windSpeed: json.current?.wind_speed_10m ?? null,
      fetchedAt: new Date().toISOString(),
      fromCache: false
    };

    await storageSet(cacheKey, JSON.stringify(payload));
    return payload;
  } catch (err) {
    const cachedRaw = await storageGet(cacheKey);
    if (cachedRaw) {
      return { ...JSON.parse(cachedRaw), fromCache: true, error: err.message };
    }
    throw err;
  }
}

export async function fetchDailyTryRates(symbols = ['USD', 'EUR', 'GBP']) {
  const today = new Date().toISOString().slice(0, 10);

  try {
    const url = `https://api.frankfurter.dev/v1/latest?base=EUR&symbols=TRY,${symbols.filter((s) => s !== 'EUR').join(',')}`;
    const res = await fetch(url);
    if (!res.ok) throw new Error('Kur isteği başarısız.');
    const data = await res.json();

    const eurToTry = data?.rates?.TRY;
    if (!eurToTry) throw new Error('TRY kuru bulunamadı.');

    const rates = {};
    for (const sym of symbols) {
      if (sym === 'EUR') {
        rates.EUR = Number(eurToTry.toFixed(4));
      } else if (data.rates[sym]) {
        rates[sym] = Number((eurToTry / data.rates[sym]).toFixed(4));
      }
    }

    const payload = {
      base: 'TRY',
      date: data.date || today,
      rates,
      fetchedAt: new Date().toISOString(),
      fromCache: false
    };

    await storageSet(FX_CACHE_KEY, JSON.stringify(payload));
    return payload;
  } catch (err) {
    const cachedRaw = await storageGet(FX_CACHE_KEY);
    if (cachedRaw) {
      return { ...JSON.parse(cachedRaw), fromCache: true, error: err.message };
    }
    throw err;
  }
}

export async function refreshDashboardModules(targetEls = {}) {
  const city = await getConfiguredCity();
  const [weatherRes, fxRes] = await Promise.allSettled([
    fetchWeatherForCity(city),
    fetchDailyTryRates(['USD', 'EUR', 'GBP'])
  ]);

  if (targetEls.weather) {
    if (weatherRes.status === 'fulfilled') {
      const w = weatherRes.value;
      targetEls.weather.textContent =
        `${w.city}: ${w.temperature}°C (Hissedilen ${w.feelsLike}°C)${w.fromCache ? ' · Önbellek' : ''}`;
    } else {
      targetEls.weather.textContent = 'Hava durumu alınamadı.';
    }
  }

  if (targetEls.fx) {
    if (fxRes.status === 'fulfilled') {
      const f = fxRes.value;
      const parts = Object.entries(f.rates).map(([k, v]) => `${k}/TRY: ${v}`);
      targetEls.fx.textContent =
        `${parts.join(' | ')} (${f.date})${f.fromCache ? ' · Önbellek' : ''}`;
    } else {
      targetEls.fx.textContent = 'Kur bilgisi alınamadı.';
    }
  }
}

window.addEventListener('settings:loaded', (e) => {
  refreshDashboardModules({
    weather: document.getElementById('weatherBox'),
    fx: document.getElementById('fxBox')
  });
  if (e.detail?.city) {
    fetchWeatherForCity(e.detail.city).catch(() => {});
  }
});

window.addEventListener('settings:updated', (e) => {
  const city = e.detail?.city;
  refreshDashboardModules({
    weather: document.getElementById('weatherBox'),
    fx: document.getElementById('fxBox')
  });
  if (city) {
    fetchWeatherForCity(city).catch(() => {});
  }
});

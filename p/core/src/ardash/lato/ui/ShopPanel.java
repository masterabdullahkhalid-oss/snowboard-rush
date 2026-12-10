package ardash.lato.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

import ardash.lato.meta.PowerUps;
import ardash.lato.meta.Shop;
import ardash.lato.meta.Treasures;
import ardash.lato.meta.Wallet;

/** Four things to spend coins and gems on. */
public class ShopPanel extends Panel {

	private static final Color[] ACCENT = { new Color(1f, 0.80f, 0.30f, 1f), new Color(1f, 0.55f, 0.35f, 1f),
			new Color(0.43f, 0.91f, 0.66f, 1f), new Color(1f, 0.45f, 0.55f, 1f) };

	private final Shop shop;
	private final Wallet wallet;

	public ShopPanel(Shop shop, Wallet wallet, Host host) {
		super(host, wallet);
		this.shop = shop;
		this.wallet = wallet;
	}

	@Override
	public String title() {
		return "Shop";
	}

	@Override
	protected String hint() {
		return "No real money, only what you earn riding";
	}

	@Override
	protected void content(Batch batch) {
		final float w = getWidth(), h = getHeight(), gap = 3f * u;
		final float cw = Math.min(38f * u, (w - gap * 5f) / 4f), ch = 62f * u;
		final float left = (w - 4f * cw - 3f * gap) * 0.5f, y = h - 21f * u - ch;
		for (int i = 0; i < Shop.NAME.length; i++) {
			final int item = i;
			final float x = left + i * (cw + gap), mid = x + cw * 0.5f;
			card(batch, x, y, cw, ch, null);
			centred(batch, Shop.NAME[i], mid, y + ch - 7.5f * u, 3.2f * u, tint(WHITE, 1f));
			centred(batch, Shop.ABOUT[i], mid, y + ch - 11.8f * u, 1.9f * u, tint(ACCENT[i], 1f));

			final float cy = y + 33f * u, size = 20f * u;
			rays(batch, mid, cy, 15f * u, ACCENT[i], 0.07f);
			final float iy = cy - size * 0.5f + MathUtils.sin(time * 2f + i * 1.3f) * u;
			if (i == Shop.KEY)
				picture(batch, TreasureArt.region(Treasures.KEY), mid - size * 0.5f, iy, size, 1f);
			else if (i == Shop.CHEST)
				picture(batch, TreasureArt.region(Treasures.CHEST), mid - size * 0.5f, iy, size, 1f);
			else
				picture(batch, PowerArt.region(i == Shop.START_SHIELD ? PowerUps.SHIELD : PowerUps.MAGNET),
						mid - size * 0.5f, iy, size, 1f);

			final String have = i == Shop.CHEST ? "A surprise" : "You have " + shop.held(i);
			final float hw = pen.width(have, 2.2f * u) + 6f * u;
			glass(batch, mid - hw * 0.5f, y + 13.5f * u, hw, 5f * u);
			centred(batch, have, mid, y + 14.9f * u, 2.2f * u, tint(WHITE, 0.9f));
			price(batch, x + 2.5f * u, y + 3f * u, cw - 5f * u, 8.5f * u, item);
		}
	}

	private void price(Batch batch, float x, float y, float w, float h, final int item) {
		final boolean can = shop.canBuy(item);
		if (can)
			button(batch, x, y, w, h, "", GOLD, true, null);
		else
			glass(batch, x, y, w, h);
		final boolean gems = shop.gemPrice(item) > 0;
		final String value = String.valueOf(gems ? shop.gemPrice(item) : shop.coinPrice(item));
		final float size = 5f * u, text = 3.2f * u;
		final float start = x + (w - size - 0.8f * u - pen.width(value, text)) * 0.5f;
		picture(batch, gems ? TreasureArt.region(Treasures.GEM) : CoinArt.region(0), start, y + (h - size) * 0.5f,
				size, 1f);
		text(batch, value, start + size + 0.8f * u, y + (h - text) * 0.5f, text,
				can ? tint(NIGHT, 1f) : tint(WHITE, 0.55f));
		area(x, y, w, h, new Runnable() {
			public void run() {
				final String result = shop.buy(item, MathUtils.random(), MathUtils.random());
				host.click(result != null);
				if (result != null)
					say(result);
				else if (shop.held(item) >= Shop.MOST)
					say("You cannot carry more");
				else
					say(shop.gemPrice(item) > wallet.gems() ? "Not enough gems" : "Not enough coins");
			}
		});
	}
}

package ca.noxid.lab;

import ca.noxid.lab.gameinfo.GameInfo;
import ca.noxid.lab.rsrc.ResourceManager;
import ca.noxid.uiComponents.BgPanel;
import ca.noxid.uiComponents.FormattedUpdateTextField;
import ca.noxid.uiComponents.UpdateTextField;

import javax.swing.*;

import com.carrotlord.string.StrTools;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;

public class BlIniDialog extends JDialog {

	private static final long serialVersionUID = 7586989452025851027L;
	private static final java.text.NumberFormat nf =
			FormattedUpdateTextField.getNumberOnlyFormat(1, 12);
	private static final byte[] TEST_STRING = new byte[] { (byte) 'T', (byte) 'e', (byte) 's', (byte) 't' };
	private JTextField lineResField = new FormattedUpdateTextField(nf);
	private JTextField entityResField = new FormattedUpdateTextField(nf);
	private JTextField tileSizeField = new FormattedUpdateTextField(nf);
	private JTextField tileWidthField = new FormattedUpdateTextField(nf);
	private JTextField mapMinXField = new FormattedUpdateTextField(nf);
	private JTextField mapMinYField = new FormattedUpdateTextField(nf);
	private JCheckBox scriptSourceField = new JCheckBox();
	private JTextField tilesetPrefixField = new UpdateTextField();
	private JTextField npcPrefixField = new UpdateTextField();
	private JTextField bgPrefixField = new UpdateTextField();
	private JTextField encodingField = new UpdateTextField();
	private JTextField imageExtensionField = new UpdateTextField();

	BlConfig config;

	BlIniDialog(final EditorApp app, java.awt.image.BufferedImage bg) {
		super(app, true);
		final GameInfo info = app.getGameInfo();
		if (EditorApp.blazed) {
			this.setCursor(ResourceManager.cursor);
		}
		config = info.getConfig();

		lineResField.setText(Integer.toString(config.getLineRes()));
		entityResField.setText(Integer.toString(config.getEntityRes()));
		tileSizeField.setText(Integer.toString(config.getTileSize()));
		tileWidthField.setText(Integer.toString(config.getTilesetWidth()));
		mapMinXField.setText(Integer.toString(config.getMapMinX()));
		mapMinYField.setText(Integer.toString(config.getMapMinY()));
		scriptSourceField.setSelected(config.getUseScriptSource());
		tilesetPrefixField.setText(config.getTilesetPrefix());
		npcPrefixField.setText(config.getNpcPrefix());
		bgPrefixField.setText(config.getBackgroundPrefix());
		encodingField.setText(config.getEncoding());
		imageExtensionField.setText(config.getImageExtension());

		JPanel projectConfigPanel = new BgPanel(bg);
		projectConfigPanel.setBorder(
				BorderFactory.createEmptyBorder(12, 12, 12, 12)
		);
		projectConfigPanel.setLayout(new GridLayout(0, 2));

		projectConfigPanel.add(new JLabel("Line Resolution"));
		projectConfigPanel.add(lineResField);
		lineResField.setToolTipText("Used for the MR/RIP engine. Disregard if you are not GIR.");
		lineResField.setColumns(13);

		projectConfigPanel.add(new JLabel("Entity Resolution"));
		projectConfigPanel.add(entityResField);
		entityResField
				.setToolTipText("Size, in map pixels, that each unit of an entity's location represents. Default 16.");

		projectConfigPanel.add(new JLabel("Tile size"));
		projectConfigPanel.add(tileSizeField);
		tileSizeField.setToolTipText("Size in pixels of each map tile. Default 16.");

		projectConfigPanel.add(new JLabel("Tileset Width"));
		projectConfigPanel.add(tileWidthField);
		tileWidthField.setToolTipText(
				"The number of tiles per row in your tileset. Set to 0 and BL will calculate it for each tileset.");

		projectConfigPanel.add(new JLabel("Map minimum width"));
		projectConfigPanel.add(mapMinXField);
		mapMinXField.setToolTipText("The smallest map width (in tiles) BL will allow you to make.");

		projectConfigPanel.add(new JLabel("Map minimum height"));
		projectConfigPanel.add(mapMinYField);
		mapMinYField.setToolTipText("The smallest map height (in tiles) BL will allow you to make.");

		JLabel checkLabel = new JLabel("Use ScriptSource files");
		scriptSourceField.setToolTipText(
				"Preserve comments, macros, etc in TSC files. Uncheck if you often use other TSC editors.");
		projectConfigPanel.add(checkLabel);
		projectConfigPanel.add(scriptSourceField);

		projectConfigPanel.add(new JLabel("Tileset Prefix"));
		projectConfigPanel.add(tilesetPrefixField);
		tilesetPrefixField.setToolTipText("Used to find map tilesets.");

		projectConfigPanel.add(new JLabel("NPC Spritesheet Prefix"));
		projectConfigPanel.add(npcPrefixField);
		npcPrefixField.setToolTipText("Used to find NPC spritesheets.");

		projectConfigPanel.add(new JLabel("Background Prefix"));
		projectConfigPanel.add(bgPrefixField);
		bgPrefixField.setToolTipText("Used to find map background images.");

		projectConfigPanel.add(new JLabel("Character Encoding"));
		projectConfigPanel.add(encodingField);
		encodingField.setToolTipText("May need to be changed for foreign language mods.");

		projectConfigPanel.add(new JLabel("Image Format"));
		projectConfigPanel.add(imageExtensionField);
		imageExtensionField.setToolTipText("Used to load images. Does not affect the game itself.");

		JButton b = new JButton(new AbstractAction() {
			private static final long serialVersionUID = 7943594021298535346L;

			@Override
			public void actionPerformed(ActionEvent e) {
				boolean reload = false;
				final String origEncoding = config.getEncoding();
				String encoding = encodingField.getText();
				try {
					new String(TEST_STRING, encoding);
				} catch (UnsupportedEncodingException e1) {
					JOptionPane.showMessageDialog(BlIniDialog.this, String.format(Messages.getString("BlIniDialog.0"), encoding), //$NON-NLS-1$
							Messages.getString("BlIniDialog.1"), JOptionPane.ERROR_MESSAGE); //$NON-NLS-1$
					return;
				}
				if (!origEncoding.equals(encoding))
					reload = true;
				String[] vals = {
						lineResField.getText(),
						entityResField.getText(),
						tileSizeField.getText(),
						tileWidthField.getText(),
						mapMinXField.getText(),
						mapMinYField.getText(),
						scriptSourceField.isSelected() + "",
						tilesetPrefixField.getText(),
						npcPrefixField.getText(),
						bgPrefixField.getText(),
						"50",
						encodingField.getText(),
						imageExtensionField.getText(),
				};
				config.set(vals);
				config.save();
				BlIniDialog.this.dispose();
				if (reload) {
					StrTools.msgBox(Messages.getString("BlIniDialog.2")); //$NON-NLS-1$
					// prompt for unsaved executable chanes
					if (!app.saveAll(true)) {
						StrTools.msgBox(Messages.getString("BlIniDialog.3")); //$NON-NLS-1$
						return;
					}
					File base = info.getBase();
					try {
						app.loadFile(base);
					} catch (IOException e1) {
						System.err.println(Messages.getString("EditorApp.147") + base); //$NON-NLS-1$
					}
				}
			}

		});
		b.setText("Save");
		projectConfigPanel.add(b);


		b = new JButton(new AbstractAction() {
			private static final long serialVersionUID = -4049226449867601453L;

			@Override
			public void actionPerformed(ActionEvent e) {
				// TODO Auto-generated method stub
				BlIniDialog.this.dispose();
			}

		});
		b.setText("Cancel");
		projectConfigPanel.add(b);
		b = new JButton(new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				int choice = JOptionPane.showConfirmDialog(
						BlIniDialog.this,
						"This will delete mis.ini and unload the current Mod.\n" +
								"Your Game and Mod files will not be deleted.\n\n" +
								"Continue?",
						"Reset Configuration",
						JOptionPane.YES_NO_OPTION,
						JOptionPane.WARNING_MESSAGE
				);

				if (choice == JOptionPane.YES_OPTION) {
					File ini = new File(
							info.getDataDirectory(),
							".miserysmagica/mis.ini"
					);

					if (app.removeini(ini)) {
						BlIniDialog.this.dispose();
					}
				}
			}
		});
		b.setText("Remove Configuration");
		projectConfigPanel.add(b);

		// Project Configuration
		String[] categories = {
				"Project Config",
				"TSC Commands",
				"End Commands",
				"Music List",
				"SFX List",
				"Equip List",
				"Map Bosses",
				"Background Types"
		};

		JList<String> categoryList = new JList<>(categories);
		categoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		categoryList.setSelectedIndex(0);
		JPanel navigationPanel = new JPanel(new BorderLayout());
		navigationPanel.setBorder(
				BorderFactory.createEmptyBorder(8, 8, 8, 8)
		);
		navigationPanel.add(
				new JScrollPane(categoryList),
				BorderLayout.CENTER
		);
		navigationPanel.setPreferredSize(new Dimension(155, 400));

		// Main Page
		CardLayout cardLayout = new CardLayout();
		JPanel contentPanel = new JPanel(cardLayout);
		contentPanel.add(
				new JScrollPane(projectConfigPanel),
				"Project Config"
		);

		// Temporary Pages
		for (int i = 1; i < categories.length; i++) {
			JPanel placeholder = new JPanel(new GridBagLayout());
			JLabel message = new JLabel(
					categories[i] + " will be available here."
			);
			placeholder.add(message);
			contentPanel.add(placeholder, categories[i]);
		}
		categoryList.addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				String selected = categoryList.getSelectedValue();
				if (selected != null) {
					cardLayout.show(contentPanel, selected);
				}
			}
		});

		JPanel mainPanel = new JPanel(new BorderLayout());
		mainPanel.add(navigationPanel, BorderLayout.WEST);
		mainPanel.add(contentPanel, BorderLayout.CENTER);

		this.setContentPane(mainPanel);
		this.pack();
		this.setLocationRelativeTo(app);
		this.setVisible(true);
		this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
	}
}

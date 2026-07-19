import javax.swing.*; import javax.swing.event.*; import java.awt.*; import java.awt.event.*; import java.io.BufferedReader;
import java.io.DataInputStream; import java.io.InputStreamReader; import java.io.File; import java.io.FileInputStream;
import java.io.FileNotFoundException; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.IOException;
import java.io.ByteArrayOutputStream; import java.io.FileOutputStream; import javax.swing.JFileChooser; import java.util.ArrayList;
import java.util.StringTokenizer; import java.util.Vector; import java.util.Stack; import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn; import javax.swing.table.JTableHeader;

public class ELPV implements ActionListener, ItemListener
{
	JFrame mainFrame;

	JDialog multipleDialog;
	JPanel titlePanel, centerPanel, mainPanel, multiplePanel, fileType;
	JRadioButton fromto, length, all, one, multiple, graphical, startNew, exit, guidelines, fileFormat, fileTypeComma, fileTypeTab;
	JTextField browse;
	JButton browseButton, uploadButton, submit, done;
	File selectedFile= null;
	JComboBox reference, specificSpecies;
	JCheckBox[] multipleSpecies;
	Vector<String> speciesList;
	ExonFileReader efr;
	JTable table;
	String selectedReference="", selectedSpecies="", selection="", delim=",";
	Stack<String> speciesStack = new Stack<String>();
	DrawExon draw;


	public static void main(String args[]) { new ELPV(); }

	public ELPV()
	{
		mainFrame=new JFrame("ExonLengthPolymorphism");
		Container contentPane=mainFrame.getContentPane();

		this.setNorthPanel();
		this.setCenterPanel();

		contentPane.setLayout(new BorderLayout());
		contentPane.add(titlePanel,BorderLayout.NORTH);
		contentPane.add(mainPanel,BorderLayout.CENTER);
		mainPanel.setBackground(new Color(255,240,245));

		mainFrame.setSize(1400,1000);
		mainFrame.setVisible(true);
		mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
	}


	private void setNorthPanel()
	{
		titlePanel=new JPanel(new BorderLayout());
		JPanel optionPanel=new JPanel(new FlowLayout(FlowLayout.CENTER,30,0));
		Font font = new Font("Helvetica",Font.BOLD,15);
		startNew=new JRadioButton("Start New");
		exit=new JRadioButton("Exit");
		guidelines=new JRadioButton("Guidelines");
		startNew.setFont(font);
		exit.setFont(font);
		guidelines.setFont(font);
		startNew.addActionListener(this);
		exit.addActionListener(this);
		guidelines.addActionListener(this);
		JLabel title = new JLabel("Exon Length Polymorphism Visualizer (ELPV)");
		font = new Font("Helvetica",Font.BOLD,40);
		JPanel head = new JPanel();
		head.setBackground(Color.WHITE);
		head.add(title);
		
		title.setFont(font);
		title.setForeground(new Color(139,58,58));
		titlePanel.add(head,BorderLayout.NORTH);
		
		optionPanel.add(startNew);
		optionPanel.add(exit);
		optionPanel.add(guidelines);
		
		titlePanel.add(optionPanel,BorderLayout.SOUTH);
	}

	private void setCenterPanel()
	{
		JPanel fileOption=new JPanel(new GridLayout(7,1)); mainPanel=new JPanel();
		fileFormat=new JRadioButton("View file format");
		fileFormat.addActionListener(this);
		JPanel submitPanel=new JPanel(); JPanel browsePanel=new JPanel(); browsePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
		JPanel button=new JPanel(new GridLayout(1,2));
		JLabel from=new JLabel("(start & stop position of exons)"); 
		JLabel len=new JLabel("(length of exons in individual species)");

		
		fileType = new JPanel(new FlowLayout(FlowLayout.LEFT,2,10));
		fileType.setVisible(false);
		fileType.add(new JLabel("Seperated By: "));
		fileTypeComma = new JRadioButton("Comma", true);
		fileTypeComma.addActionListener(this);
		fileTypeTab = new JRadioButton("Tab");
		fileTypeTab.addActionListener(this);
		ButtonGroup bg = new ButtonGroup();
		bg.add(fileTypeComma);
		bg.add(fileTypeTab);
		fileType.add(fileTypeComma);
		fileType.add(fileTypeTab);
		


		centerPanel=new JPanel();
		JLabel upload=new JLabel("Submit File Details");
		Font font = new Font("URW Chancery L",Font.BOLD,30);
		upload.setFont(font);
		fromto=new JRadioButton("FROM & TO");
		length=new JRadioButton("EXON LENGTH");

		Font font1 = new Font("DejaVu Serif",Font.BOLD,20);
		fromto.setFont(font1);
		length.setFont(font1);

		ButtonGroup b1=new ButtonGroup();
		b1.add(fromto);
		b1.add(length);
		fromto.addActionListener(this);
		length.addActionListener(this);

		browse = new JTextField(20);
		browse.setEditable(false);
		browseButton =new JButton("Browse");
		browseButton.setEnabled(false);
		browseButton.addActionListener(this);

		
		uploadButton=new JButton("Upload");
		uploadButton.addActionListener(this);
		uploadButton.setEnabled(false);
		browsePanel.add(browseButton);
		submitPanel.add(uploadButton);
		uploadButton.setPreferredSize(new Dimension(150,35));

		button.add(browse);
		button.add(browsePanel);

		fileOption.add(fromto);
		fileOption.add(from);
		fileOption.add(length);
		fileOption.add(len);
		fileOption.add(fileType);
		fileOption.add(button);
		fileOption.add(submitPanel);

		JPanel formatPanel=new JPanel(new BorderLayout());
		formatPanel.add(upload,BorderLayout.NORTH);
		formatPanel.add(fileFormat,BorderLayout.EAST);
		formatPanel.setBackground(Color.WHITE);
		fileFormat.setBackground(Color.WHITE);
		font1 = new Font("DejaVu Serif",Font.ITALIC,15);
		fileFormat.setFont(font1);
		fileFormat.setForeground(Color.RED);


		centerPanel.add(formatPanel);
		centerPanel.add(fileOption);
		centerPanel.setBackground(Color.WHITE);

		mainPanel.add(centerPanel);
	}
	
	private void viewFileFormat()
	{
		JLabel file[]= new JLabel[9];
		file[0]= new JLabel("File Name: "+"FileName.txt/.csv"+ "   (Please upload .txt OR .csv files only)");
		file[0].setForeground(Color.RED);
		file[1]= new JLabel("General Format: Species Name,StartExon,Intron........,EndExon");
		file[1].setForeground(Color.BLUE);
		file[2]= new JLabel("EXAMPLE FILE:");
		file[2].setForeground(Color.GREEN);
		file[3]=new JLabel("Arabidopsis,622,110,89,100,45,92,100,95,111,328,157,80,342");
		file[4]= new JLabel ("Rice,610,754,98,117,45,73,100,116,101,556,88,238,69,120,294");
		file[5]= new JLabel ("Castor,651,386,89,146,45,98,100,132,101,1037,157,90,236");
		file[6]= new JLabel ("Glycine Max,567,84,89,122,45,77,100,97,101,586,157,97,215");
		file[7]= new JLabel ("Sorghum,688,779,89,81,45,91,100,124,101,244,86,129,71,125,281");
		file[8]= new JLabel ("Beeta Vulgaris,593,496,89,125,45,85,100,149,101,382,20");

		JDialog fileFormatDialog = new JDialog(mainFrame,"File Format");
		fileFormatDialog.setLayout(new GridLayout(9,1));
		for (int i=0;i<file.length;i++) fileFormatDialog.add(file[i]);
		fileFormatDialog.setSize(500,200);
		fileFormatDialog.setLocation(40,265);
		fileFormatDialog.setResizable(false);
		fileFormatDialog.setVisible(true);
	}
  

	public void actionPerformed(ActionEvent e)
	{
		String command=e.getActionCommand().toString();
		if (command.equals("Browse")){this.browseFile();}
		else if (command.equals("FROM & TO")) JOptionPane.showMessageDialog(this.mainFrame,"Sorry!! These Feature is Not enabled Yet!!");
		else if (command.equals("EXON LENGTH")) this.showOptions();
		else if (command.equals("Tab")) delim="\t";
		else if (command.equals("Upload")) this.workingPanel();
		else if (command.equals("ALL")) selection="ALL";
		else if (command.equals("Specific  Species")) selection="SPECIFIC";
		else if (command.equals("Multiple")) this.setMultiplePanel();
		else if (command.equals("Done")) this.setSelectedSpecies();
		else if (command.equals("GRAPHICAL VIEW")) new DrawExon(efr);
		else if (command.equals("Submit")) this.startCompare();
		else if (command.equals("Start New")) { mainFrame.setVisible(false); new ELPV(); }
		else if (command.equals("Exit")) System.exit(0);
		else if (command.equals("Guidelines")) this.showGuidelines();
		else if (command.equals("View file format")) this.viewFileFormat();
	}
	
	private void showGuidelines()
	{
		try 
		{
			Desktop ds = Desktop.getDesktop();
			ds.open(new File("Guidlines.pdf"));
		}
		catch(Exception e) {  }
	}

	private void showOptions() { browse.setEditable(true); browseButton.setEnabled(true); fileType.setVisible(true); }

	private void startCompare()
	{
		if(!(this.checkOptions())) return;
		if(selection=="ALL")  new DrawExon(selection,efr,this.getReference(),this.getSample());
		else if(selection=="MULTIPLE") new DrawExon(selection,efr,this.getReference(),this.getMultipleSpecies());
		else if((selection=="SPECIFIC")) new DrawExon(selection,efr,this.getReference(),this.getSpecificSpecies());
	}
	
	private boolean checkOptions()
	{
		if(selectedReference.equals("") || selectedReference.equals("--Select Species--"))
			{ JOptionPane.showMessageDialog(this.mainFrame,"Please select reference"); return false;  }
		if(selection.equals("")) { JOptionPane.showMessageDialog(this.mainFrame,"Please select species to be compared"); return false;  }
		if(selection.equals("SPECIFIC") && (selectedSpecies.equals("") || selectedSpecies.equals("--Select Species--"))) 
			{ JOptionPane.showMessageDialog(this.mainFrame,"Please select species"); return false;  }
		if(selection.equals("MULTIPLE") && speciesStack.empty()) 
			{ JOptionPane.showMessageDialog(this.mainFrame,"No species selected"); return false;  }
		
		return true;
	}

	private ArrayList<ArrayList<Integer>> getMultipleSpecies()
	{
		ArrayList<ArrayList<Integer>> multiple = new ArrayList<ArrayList<Integer>>();

		while(!(speciesStack.empty())) multiple.add(efr.getExonsFor(speciesStack.pop()));
		return multiple;
	}

	private ArrayList<Integer> getReference() { return efr.getExonsFor(selectedReference); }

	private ArrayList<ArrayList<Integer>> getSpecificSpecies()
	{
		ArrayList<ArrayList<Integer>> specific = new ArrayList<ArrayList<Integer>>();
		specific.add(efr.getExonsFor(selectedSpecies));
		return specific;
	}

	private ArrayList<ArrayList<Integer>> getSample()
	{
		ArrayList<ArrayList<Integer>> sample = new ArrayList<ArrayList<Integer>>();
		ArrayList<String> species = efr.getSpeciesNames();
		for(int i=0;i<species.size();i++) if(species.get(i)!=selectedReference) sample.add(efr.getExonsFor(species.get(i)));

		return sample;
	}

	private void browseFile()
	{
		JFileChooser file=new JFileChooser();
		file.setFileSelectionMode(JFileChooser.FILES_ONLY);
		int result=file.showOpenDialog(mainFrame);
		if(result==JFileChooser.CANCEL_OPTION) return;
		selectedFile=file.getSelectedFile();
		browse.setText(selectedFile.getPath());

		if(selectedFile!=null) uploadButton.setEnabled(true);
	}


	private void workingPanel()
	{
		try
		{
			if(!(isSupportedFile())) throw new UnsupportedFileFormatException();
			efr = new ExonFileReader(selectedFile,delim);
		}
		catch(UnsupportedFileFormatException e) 
		{ 
			JOptionPane.showMessageDialog(this.mainFrame, "Unsupported File Format! Check View File Format option for correct file format"); 
			browse.setText("");
			delim=",";
			selectedFile=null;
			return; 
		}
		catch(Exception e1)  {  JOptionPane.showMessageDialog(this.mainFrame, "File Processing Error!!!"); return; }
			
		mainPanel.removeAll();

		
		table = new JTable(new MyTableModel(efr));
		table.setEnabled(false);

		Font fon = new Font("URW Chancery L",Font.BOLD,30);
		graphical=new JRadioButton("GRAPHICAL VIEW");
		graphical.setBackground(Color.BLACK);
		graphical.addActionListener(this);
		graphical.setFont(fon);
		graphical.setForeground(Color.RED);

		table.setRowHeight(40);

		table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

		TableColumn column = table.getColumnModel().getColumn(0);
		column.setPreferredWidth(100);

		Font font = new Font("Liberation Serif",Font.BOLD,30);

		Font font1 = new Font("Liberation Serif",Font.BOLD,20);

		JTableHeader header = table.getTableHeader();
		header.setForeground(Color.BLUE);
		header.setFont(font1);

		specificSpecies=new JComboBox(efr.getSpeciesInVector());
		specificSpecies.addItemListener(this);

		JPanel speciesPanel=new JPanel(),
		optionPanel=new JPanel(new GridLayout(6,1)),
		onePanel=new JPanel(),
		submitPanel=new JPanel(),
		selectPanel=new JPanel(new GridLayout(3,1));


		JLabel refLabel=new JLabel("Select Reference");
		refLabel.setFont(font);
		reference=new JComboBox(efr.getSpeciesInVector());
		reference.addItemListener(this);

		speciesPanel.add(refLabel);
		speciesPanel.add(reference);

		JLabel options= new JLabel("Compare Against");
		options.setFont(font);

		all=new JRadioButton("ALL");
		all.addActionListener(this);
		one=new JRadioButton("Specific  Species");
		one.addActionListener(this);
		multiple=new JRadioButton("Multiple");
		multiple.addActionListener(this);

		ButtonGroup b1=new ButtonGroup();
		b1.add(all);
		b1.add(one);
		b1.add(multiple);

		onePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
		onePanel.add(one);
		onePanel.add(specificSpecies);



		optionPanel.add(speciesPanel);
		optionPanel.add(options);
		optionPanel.add(all);
		optionPanel.add(onePanel);
		optionPanel.add(multiple);

		submit=new JButton("Submit");
		submit.addActionListener(this);
		submitPanel.add(submit);

		JPanel graphicalPanel = new JPanel();
		graphicalPanel.setBackground(Color.BLACK);
		graphicalPanel.add(graphical);

		JPanel tablePanel=new JPanel(new BorderLayout());
		tablePanel.add(graphicalPanel,BorderLayout.NORTH);
		tablePanel.add(new JScrollPane(table,
		ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS),BorderLayout.CENTER);


		selectPanel.add(optionPanel);
		selectPanel.add(submitPanel);

		mainPanel.setLayout(new BorderLayout());
		mainPanel.add(selectPanel,BorderLayout.EAST);
		mainPanel.add(new JScrollPane(tablePanel),BorderLayout.CENTER);

		mainFrame.setVisible(true);

	}

	private boolean isSupportedFile() { return ((selectedFile.getPath().endsWith(".txt")) || (selectedFile.getPath().endsWith(".csv"))); }
	
	public void itemStateChanged(ItemEvent e)
	{
		JComboBox selected = (JComboBox) e.getSource();
		String item=e.getItem().toString();
		if(item!="--Select Species--")
		{
			if(selected==reference)
			{
				selectedReference=item;
				table.setRowSelectionInterval(efr.getSpeciesNames().indexOf(item),efr.getSpeciesNames().indexOf(item));
				table.setSelectionBackground(new Color(0,191,255));
			
			}
			else if(selected==specificSpecies) selectedSpecies=item;
		}
	}

	private void setMultiplePanel()
	{
		selection = "MULTIPLE";
		ArrayList<String> speciesNames=efr.getSpeciesNames();
		multiplePanel = new JPanel(new GridLayout(10, speciesNames.size()));

		multipleSpecies=new JCheckBox[speciesNames.size()];
		multipleDialog = new JDialog(mainFrame,"Multiple Selection");

		JLabel select = new JLabel("Please check the species to be compared");
		select.setFont(new Font("Helvetica",Font.BOLD,15));
		select.setForeground(new Color(139,58,58));

		
		done = new JButton("Done");
		done.addActionListener(this);
		
		JPanel donePanel = new JPanel();
		donePanel.add(done);

		multipleDialog.setLayout(new BorderLayout());
		multipleDialog.add(select,BorderLayout.NORTH);
		for(int i=0;i<speciesNames.size();i++)
		{
			multipleSpecies[i]=new JCheckBox(speciesNames.get(i));
			multiplePanel.add(multipleSpecies[i]);
		}
		multipleDialog.add(multiplePanel, BorderLayout.WEST);
		multipleDialog.add(donePanel,BorderLayout.SOUTH);
		multipleDialog.pack();
		
		//multipleDialog.setLocation(900,450);
		multipleDialog.setResizable(false);
		multipleDialog.setVisible(true);
	}

	private void setSelectedSpecies()
	{
		speciesStack.clear();
		for(int i=0;i<efr.getSpeciesNum();i++)
		if(multipleSpecies[i].isSelected()) speciesStack.push(multipleSpecies[i].getText());
		multipleDialog.setVisible(false);
	}
}


class ExonFileReader
{
	ArrayList<String> fileContents = new ArrayList<String>(), speciesNames = new ArrayList<String>();

	ArrayList<ArrayList<Integer>> exonLength;
	int speciesNum=0;
	String delim;


	public ExonFileReader(File file, String delim) throws FileNotFoundException, IOException, UnsupportedFileFormatException
	{
		this.delim=delim;
		if(!(file.exists())) throw new FileNotFoundException();
		BufferedReader br = new BufferedReader(new InputStreamReader(new DataInputStream(new FileInputStream(file))));
		String line="";
		StringTokenizer st;
		while((line=br.readLine())!=null) { fileContents.add(line); speciesNum++; }

		boolean isName;
		ArrayList<Integer> indExonList;
		exonLength = new ArrayList<ArrayList<Integer>>(); 

		for(int i=0;i<speciesNum;i++)
		{
			isName = true;
			st = new StringTokenizer(fileContents.get(i),delim);
			if(st.countTokens()==0 || st.countTokens()==1) break;
			indExonList = new ArrayList<Integer>();
			while(st.hasMoreTokens())
			{
				if(isName) { speciesNames.add(st.nextToken()); isName = false; }
				else indExonList.add(Integer.parseInt(st.nextToken()));
			}
			exonLength.add(indExonList);
		}
		
		if(speciesNames.size()==0 && exonLength.size()==0) throw new UnsupportedFileFormatException();
	}

	public ArrayList<String> getSpeciesNames() { return this.speciesNames; }

	public ArrayList<ArrayList<Integer>> getExonIntrons() { return this.exonLength; }

	public int getSpeciesNum() { return this.speciesNum; }

	public String[][] getFileContents()
	{
		int colNum = this.maxExonNum()+1 , rowNum = this.getSpeciesNum();

		String[][] data = new String[rowNum][colNum];
		StringTokenizer st;
		int i,j;
		for(i=0;i<rowNum;i++) 
		{
			j=0;
			st = new StringTokenizer(fileContents.get(i),delim); 
			while(st.hasMoreTokens()) { data[i][j]=st.nextToken(); j++; }
		}
		return data;
	}

	public String[] getExonColumn()
	{
		int maxColNum = this.maxExonNum();
		String[] colName = new String[maxColNum];
		colName[0]="Species";
		for (int i=1;i<maxColNum;i++) colName[i] = ((i%2)==0)?"Intron":"Exon";
		return colName;
	}

	public int maxExonNum()
	{
		int max = exonLength.get(0).size();; 
		for(int i=0;i<(this.exonLength.size()-1);i++)  max = max>exonLength.get(i+1).size()?max:exonLength.get(i+1).size();
		return (max+1);
	}
	public Vector<String> getSpeciesInVector()
	{
		Vector<String> list = new Vector<String>();
		ArrayList<String> speciesNames = this.getSpeciesNames();
		list.addElement("--Select Species--");
		for(int i=0;i<this.getSpeciesNum();i++) 
			list.addElement(speciesNames.get(i));
		return list;
	}

	public ArrayList<Integer> getExonsFor(String species) {  return exonLength.get(speciesNames.indexOf(species)); }
	
	public String getSpeciesNameFor(ArrayList<Integer> list)
	{
		return speciesNames.get(exonLength.indexOf(list)); 
	}
	
	public ArrayList<String> getSampleSpeciesNames(ArrayList<ArrayList<Integer>> sample)
	{
		ArrayList<String> sampleNames = new ArrayList<String>();
		for(int i=0;i<sample.size();i++) sampleNames.add(speciesNames.get(exonLength.indexOf(sample.get(i))));
		return sampleNames;
	}
}

class UnsupportedFileFormatException extends Exception { }


class MyTableModel extends AbstractTableModel
{
	String [] colHeadings;

	String [][] rowData;
	int colNum, rowNum;

	public MyTableModel(ExonFileReader efr)
	{
		colHeadings = efr.getExonColumn();
		rowData = efr.getFileContents();
		colNum = efr.maxExonNum();
		rowNum = efr.getSpeciesNum();
	}


	public String getColumnName(int col) { return this.colHeadings[col]; }
	public int getRowCount() { return this.rowNum; }
	public int getColumnCount() { return this.colNum; }
	public Object getValueAt(int row, int col) { return this.rowData[row][col]; }
	public boolean isCellEditable(int row, int col) { return true; }
	public void setValueAt(String value, int row, int col) { this.rowData[row][col] = value; fireTableCellUpdated(row, col); }
}

class DrawExon extends JPanel implements ActionListener, ChangeListener, ItemListener
{
	ArrayList<String> speciesNames;
	ArrayList<Integer> reference, referenceWidth;
	ArrayList<ArrayList<Integer>> exonLength, sample;
	ArrayList<ArrayList<Color>> colorTag;
	ArrayList<ArrayList<Integer>> widthTag;
	String selection, referenceName;
	JFrame frame, colorChoose;
	JDialog saveImage;
	int x,y,heigth,width;
	Font sFont, nFont, legendFont;
	JRadioButton viewLegends, ownColor, saveAs, restore, exonColor, intronColor, splittedExonColor, variedExonColor;
	JSlider redSlider, greenSlider, blueSlider;
	JComboBox colorSelector;
	Color exonRGB, intronRGB, splittedExonRGB, variedExonRGB, sNames, eNum, exon, intron;;
	
	JButton saveChanges, exonButton, intronButton, splittedExonButton, variedExonButton, saveBLKWHT, saveRGB;
	JPanel sliderMainPanel, sliderPanel;
	String checkOption="";

	public DrawExon (String selection, ExonFileReader efr, ArrayList<Integer> reference, ArrayList<ArrayList<Integer>> sample)
	{
		this.selection=selection;
		this.reference=reference;
		this.sample=sample;
		
		referenceName = efr.getSpeciesNameFor(reference);
		speciesNames = efr.getSampleSpeciesNames(sample);
		
		exonRGB=Color.GREEN; intronRGB=Color.BLACK; splittedExonRGB=Color.RED; variedExonRGB=Color.YELLOW;
		
		this.addInfoTag();
		
		this.setPreferredSize(this.getDimensions(efr));
		
		sFont=new Font("Liberation Serif",Font.BOLD,20);
		nFont=new Font("Liberation Serif",Font.BOLD,15);

		sNames = new Color(139,58,58);
		eNum = Color.BLUE;

		frame = new JFrame("Comparison View");
		JPanel main = new JPanel();
		main.add(this);
		JScrollPane jp = new JScrollPane(main);
		jp.getVerticalScrollBar().setUnitIncrement(16);
		
		legendFont=new Font("Century Schoolbook L",Font.BOLD,20);
		JPanel optionPanel =new JPanel(new FlowLayout(FlowLayout.CENTER,100,5));
		viewLegends=new JRadioButton("View Legends");
		ownColor=new JRadioButton("Set My Own Color");
		saveAs=new JRadioButton("Save Image");
		restore = new JRadioButton("Set Default Color");
		ButtonGroup b1=new ButtonGroup();
		b1.add(viewLegends);
		b1.add(ownColor);
		b1.add(saveAs);
		b1.add(restore);
		
		viewLegends.addActionListener(this);
		ownColor.addActionListener(this);
		saveAs.addActionListener(this);
		restore.addActionListener(this);
		
		viewLegends.setFont(legendFont);
		ownColor.setFont(legendFont);
		saveAs.setFont(legendFont);
		restore.setFont(legendFont);
		
		optionPanel.add(viewLegends);
		optionPanel.add(ownColor);
		optionPanel.add(restore);
		optionPanel.add(saveAs);
	
		Container cp = frame.getContentPane();
		cp.setLayout(new BorderLayout());
		cp.add(optionPanel, BorderLayout.NORTH);
		cp.add(jp,BorderLayout.CENTER);
		frame.setExtendedState(Frame.MAXIMIZED_BOTH);
                frame.setSize(400,400);
		frame.setVisible(true);
	}
	
	public DrawExon (ExonFileReader efr) 
	{
		selection = "GRAPHICAL";
		speciesNames = efr.getSpeciesNames();
		exonLength = efr.getExonIntrons();

		this.setPreferredSize(this.getDimensions(efr));
		sFont=new Font("Liberation Serif",Font.BOLD,20);
		nFont=new Font("Liberation Serif",Font.BOLD,15);

		sNames = new Color(139,58,58);
		eNum = Color.BLUE; 
		exon = Color.GREEN;
		intron = Color.BLACK;


		frame = new JFrame("Graphical View");
		JPanel main = new JPanel();
		main.add(this);
		JScrollPane jp = new JScrollPane(main);
		jp.getVerticalScrollBar().setUnitIncrement(16);
		
		legendFont=new Font("Century Schoolbook L",Font.BOLD,30);
		JPanel legends = new JPanel(new FlowLayout(FlowLayout.CENTER,10,10));
		legends.setBackground(new Color(128,138,135)); 
		JLabel green = new JLabel("EXONS    ");
		green.setForeground(Color.GREEN); green.setFont(legendFont);
		JLabel black = new JLabel("INTRONS  ");
		black.setForeground(Color.BLACK); black.setFont(legendFont);
		legends.add(green); legends.add(black);

		Container cp = frame.getContentPane();
                frame.setSize(400,400);

		cp.setLayout(new BorderLayout());
		cp.add(legends, BorderLayout.NORTH);
		cp.add(jp,BorderLayout.CENTER);
		frame.setExtendedState(Frame.MAXIMIZED_BOTH);
		frame.setVisible(true);
	}

	private Dimension getDimensions(ExonFileReader efr)
	{
		if(selection.equals("GRAPHICAL")) return new Dimension(efr.maxExonNum()*80,speciesNames.size()*110);
		else return new Dimension((this.reference.size()*150)+100,(speciesNames.size()*150)+100);
	}
	
	public void actionPerformed(ActionEvent e)
	{
		String command=e.getActionCommand().toString();
		if (command.equals("View Legends")) this.showLegends();
		else if (command.equals("Set My Own Color")) this.setChooseColorPanel();
		else if (command.equals("Save Image")){this.saveImage();}
		else if (command.equals("Set Exon Color")) this.setCheckOption("Exon");
		else if (command.equals("Set Intron Color")) this.setCheckOption("Intron");
		else if (command.equals("Set Splitted Color"))  this.setCheckOption("splittedExon");
		else if (command.equals("Set Varied Exon Color")) this.setCheckOption("variedExon");
		else if (command.equals("Save Changes")) this.saveChanges();
		else if (command.equals("RGB Format")) this.saveRGBFormat();
		else if (command.equals("Black & White Format")) this.saveBLKWHTFormat();
		else if (command.equals("Set Default Color")) this.setDefaultColor();
	}
	
	private void setDefaultColor()
	{
		exonRGB = Color.GREEN;
		intronRGB = Color.BLACK;
		variedExonRGB = Color.YELLOW;
		splittedExonRGB = Color.RED;
		this.addInfoTag();
		this.update(getGraphics());
	}
	
	private void saveRGBFormat()
	{
		JFileChooser fc = new JFileChooser();
		int result=fc.showSaveDialog(frame);
		
		if(result==JFileChooser.CANCEL_OPTION) return;
		if(fc.getSelectedFile().exists()) {  JOptionPane.showMessageDialog(saveImage,"File Already exits!"); return;  }
		
		BufferedImage bi = new BufferedImage(this.getWidth(),this.getHeight(), BufferedImage.TYPE_INT_RGB);  
		Graphics2D g2 = bi.createGraphics();   
		this.paint(g2);  
		g2.dispose();
		try { ImageIO.write(bi,"jpg",new File(fc.getSelectedFile().getPath())); }  
		catch(IOException ioe) { }
		saveImage.setVisible(false);
	}
	
	private void saveBLKWHTFormat()
	{
		JFileChooser fc = new JFileChooser();
		int result=fc.showSaveDialog(frame);
		
		if(result==JFileChooser.CANCEL_OPTION) return;
		if(fc.getSelectedFile().exists()) {  JOptionPane.showMessageDialog(saveImage,"File Already exits!"); return;  }
		
		BufferedImage bi = new BufferedImage(this.getWidth(),this.getHeight(), BufferedImage.TYPE_BYTE_GRAY);  
		Graphics2D g2 = bi.createGraphics();   
		this.paint(g2);  
		g2.dispose();
		try { ImageIO.write(bi,"jpg",new File(fc.getSelectedFile().getPath())); }  
		catch(IOException ioe) { } 
		saveImage.setVisible(false);
	}
	
	private void saveImage()
	{
		saveImage =new JDialog(frame, "Save Image");
		JLabel option=new JLabel("Save Image In");
		option.setFont(new Font("Liberation Serif",Font.BOLD,20));
		option.setForeground(Color.RED);
		saveBLKWHT=new JButton("Black & White Format");
		saveBLKWHT.addActionListener(this);
		saveRGB=new JButton("RGB Format");
		saveRGB.addActionListener(this);
		
		saveImage.setLayout(new GridLayout(3,1));
		saveImage.add(option);
		saveImage.add(saveBLKWHT);
		saveImage.add(saveRGB);
		saveImage.setSize(400,100);
		saveImage.setLocation(400,50);
		saveImage.setResizable(false);
		saveImage.setVisible(true);
	}
	
	private void saveChanges()
	{
		exonRGB = exonButton.getBackground();
		intronRGB = intronButton.getBackground();
		splittedExonRGB = splittedExonButton.getBackground();
		variedExonRGB = variedExonButton.getBackground();
		colorChoose.setVisible(false);
		this.addInfoTag();
		this.update(getGraphics());
	}
	
	private void setCheckOption(String selection)
	{
		sliderMainPanel.removeAll();
		
		checkOption=selection;
		
		sliderMainPanel.add(getSliderPanel()); 
		sliderMainPanel.setVisible(true);
		
		colorChoose.setVisible(true);
	}
	
	private JPanel getSliderPanel()
	{
		sliderPanel=new JPanel(new GridLayout(6,1));
		JLabel chooseColor = new JLabel("Choose Color: ");
		chooseColor.setFont(new Font("Liberation Serif",Font.BOLD,20));
		chooseColor.setForeground(Color.MAGENTA);
		JLabel OR = new JLabel("OR");
		OR.setFont(new Font("Liberation Serif",Font.BOLD,25));
		JLabel own = new JLabel("Make My Own Color");
		own.setForeground(Color.BLUE);
		own.setFont(new Font("Liberation Serif",Font.BOLD,20));
		JLabel red=new JLabel("RED");
		JLabel green=new JLabel("GREEN");
		JLabel blue=new JLabel("BLUE");
		
		colorSelector = new JComboBox(this.getColorVector());
		colorSelector.addItemListener(this);
		
		redSlider=new JSlider(0,255,1);
		redSlider.addChangeListener(this);
		blueSlider=new JSlider(0,255,1);
		blueSlider.addChangeListener(this);
		greenSlider=new JSlider(0,255,1);
		greenSlider.addChangeListener(this);
		
		
		
		JPanel redPanel=new JPanel();
		redPanel.add(new JLabel("RED"));
		redPanel.add(redSlider);
		redPanel.setBackground(new Color(255,225,224));
		JPanel greenPanel=new JPanel();
		greenPanel.add(new JLabel("GREEN"));
		greenPanel.add(blueSlider);
		greenPanel.setBackground(new Color(255,225,224));
		JPanel bluePanel=new JPanel();
		bluePanel.add(new JLabel("BLUE"));
		bluePanel.add(greenSlider);
		bluePanel.setBackground(new Color(255,225,224));
		
		JPanel choose = new JPanel();
		choose.setBackground(new Color(255,225,224));
		choose.add(chooseColor); choose.add(colorSelector);
		
		JPanel labelsOR = new JPanel();
		labelsOR.setBackground(new Color(255,225,224));
		labelsOR.add(OR);
		
		JPanel labelsOWN = new JPanel();
		labelsOWN.setBackground(new Color(255,225,224));
		labelsOWN.add(own);
		
		sliderPanel.add(choose);
		sliderPanel.add(labelsOR);
		sliderPanel.add(labelsOWN);
		sliderPanel.add(redPanel);
		sliderPanel.add(greenPanel);
		sliderPanel.add(bluePanel);
		
		return sliderPanel;
	}
	
	private Vector<String> getColorVector()
	{
		Vector<String> color = new Vector<String>();
		color.addElement("--Select Color--");
		color.addElement("WHITE"); color.addElement("BLACK"); color.addElement("DARK_GRAY");
		color.addElement("LIGHT_GRAY"); color.addElement("GRAY"); color.addElement("BLUE"); 
		color.addElement("CYAN"); color.addElement("GREEN"); color.addElement("MAGENTA"); 
		color.addElement("ORANGE"); color.addElement("PINK"); color.addElement("RED"); 
		color.addElement("YELLOW");
		
		return color;
	}
	
	public void itemStateChanged(ItemEvent e)
	{
		String color = e.getItem().toString();
		if(color.equals("--Select Color--")) return;
		if(checkOption.equals("Exon")) exonButton.setBackground(this.getColorFor(color));
		else if(checkOption.equals("Intron")) intronButton.setBackground(this.getColorFor(color));
		else if(checkOption.equals("splittedExon")) splittedExonButton.setBackground(this.getColorFor(color));
		else if(checkOption.equals("variedExon")) variedExonButton.setBackground(this.getColorFor(color));
	}
	
	private Color getColorFor(String color)
	{

          if(color.equals("BLACK"))
            return Color.BLACK;
          else if(color.equals("WHITE"))
            return Color.WHITE;
          else if(color.equals("DARK_GRAY"))
            return Color.DARK_GRAY;
          else if(color.equals("LIGHT_GRAY"))
            return Color.LIGHT_GRAY;
          else if(color.equals("GRAY"))
            return Color.GRAY;
          else if(color.equals("BLUE"))
            return Color.BLUE;
          else if(color.equals("CYAN"))
            return Color.CYAN;
          else if(color.equals("GREEN"))
            return Color.GREEN;
          else if(color.equals("MAGENTA"))
            return Color.MAGENTA;
          else if(color.equals("ORANGE"))
            return Color.ORANGE;
          else if(color.equals("PINK"))
            return Color.PINK;
          else if(color.equals("RED"))
            return Color.RED;
          else 
            return Color.YELLOW;
         }
	
	public void stateChanged(ChangeEvent e)
	{
		JSlider slider = (JSlider) e.getSource();
		int red=0,blue=0,green=0;
		
		if(slider==redSlider) red=slider.getValue();
		else if(slider==blueSlider) blue=slider.getValue();
		else if(slider==greenSlider) green=slider.getValue();
		
		if (checkOption.equals("Exon")) exonButton.setBackground(new Color(red,green,blue));
		else if (checkOption.equals("Intron")) intronButton.setBackground(new Color(red,green,blue));
		else if (checkOption.equals("splittedExon")) splittedExonButton.setBackground(new Color(red,green,blue));
		else if (checkOption.equals("variedExon")) variedExonButton.setBackground(new Color(red,green,blue));
	}
	
	private void setChooseColorPanel()
	{
		sliderMainPanel = new JPanel(new GridLayout(1,1));
		JLabel select =new JLabel("PLEASE SELECT YOUR OPTION");
		select.setFont(new Font("Liberation Serif",Font.BOLD,30));
		sliderMainPanel.add(select);
		sliderMainPanel.setBackground(new Color(255,225,224));
		
		exonColor=new JRadioButton("Set Exon Color");
		intronColor=new JRadioButton("Set Intron Color");
		splittedExonColor=new JRadioButton("Set Splitted Color");
		variedExonColor=new JRadioButton("Set Varied Exon Color");
		
		exonColor.setForeground(Color.YELLOW);
		intronColor.setForeground(Color.YELLOW);
		splittedExonColor.setForeground(Color.YELLOW);
		variedExonColor.setForeground(Color.YELLOW);
		exonColor.setBackground(Color.BLACK);
		intronColor.setBackground(Color.BLACK);
		splittedExonColor.setBackground(Color.BLACK);
		variedExonColor.setBackground(Color.BLACK);
		
		ButtonGroup b1=new ButtonGroup();
		b1.add(exonColor);
		b1.add(intronColor);
		b1.add(splittedExonColor);
		b1.add(variedExonColor);
		exonColor.addActionListener(this);
		intronColor.addActionListener(this);
		splittedExonColor.addActionListener(this);
		variedExonColor.addActionListener(this);
		
		JPanel radioPanel=new JPanel();
		radioPanel.add(exonColor);
		radioPanel.add(intronColor);
		radioPanel.add(splittedExonColor);
		radioPanel.add(variedExonColor);
		radioPanel.setBackground(Color.BLACK);
		
		JPanel showChangePanel=new JPanel(new GridLayout(5,2,10,10));
		exonButton=new JButton("");
		intronButton=new JButton("");
		splittedExonButton=new JButton("");
		variedExonButton=new JButton("");
		
		exonButton.setEnabled(false); exonButton.setBackground(exonRGB);
		intronButton.setEnabled(false); intronButton.setBackground(intronRGB);
		splittedExonButton.setEnabled(false);splittedExonButton.setBackground(splittedExonRGB);
		variedExonButton.setEnabled(false); variedExonButton.setBackground(variedExonRGB);
		showChangePanel.add(new JLabel("EXON"));
		showChangePanel.add(exonButton);
		showChangePanel.add(new JLabel("INTRON"));
		showChangePanel.add(intronButton);
		showChangePanel.add(new JLabel("SPLITTED EXONS"));
		showChangePanel.add(splittedExonButton);
		showChangePanel.add(new JLabel("VARIED EXONS"));
		showChangePanel.add(variedExonButton);
		showChangePanel.setBackground(new Color(255,225,224));
		
		JPanel save=new JPanel();
		saveChanges=new JButton("Save Changes");
		saveChanges.addActionListener(this);
		saveChanges.setPreferredSize(new Dimension(200,30));
		save.add(saveChanges);
		save.setBackground(new Color(255,225,224));
		
		JPanel colorChooser=new JPanel(new BorderLayout());
		colorChooser.add(radioPanel,BorderLayout.NORTH);
		colorChooser.add(sliderMainPanel,BorderLayout.CENTER);
		colorChooser.add(showChangePanel,BorderLayout.EAST);
		
		colorChooser.add(save,BorderLayout.SOUTH);
		
		colorChoose = new JFrame("Color Chooser");
		Container cp = colorChoose.getContentPane();
		cp.add(colorChooser);
		colorChoose.setSize(900,300);
		colorChoose.setVisible(true);
	}
	
	private void showLegends()
	{
		JPanel legends[]= new JPanel[4];
		JButton legendButton[]= new JButton[4];
		JLabel legendLabel[]= new JLabel[4];
	
		legendLabel[0]=new JLabel("EXON");
		legendLabel[1]=new JLabel("INTRON");
		legendLabel[2]=new JLabel("SPLITTED EXONS");
		legendLabel[3]=new JLabel("VARIED EXONS");
		
		for (int i=0;i<4;i++)
		{
			legendLabel[i].setFont(new Font("Liberation Serif",Font.BOLD,20));
			legendLabel[i].setForeground(Color.BLUE);
		}
		
		for (int i=0;i<4;i++)
		{
			legendButton[i]=new JButton("");
			legendButton[i].setPreferredSize(new Dimension(100,30));	
			legendButton[i].setEnabled(false);
			legendButton[i].setBorder(null);
		}
		
		legendButton[0].setBackground(exonRGB);
		legendButton[1].setBackground(intronRGB);
		legendButton[2].setBackground(splittedExonRGB);
		legendButton[3].setBackground(variedExonRGB);	
		
		for (int i=0;i<4;i++) 
		{
			legends[i]=new JPanel();
			legends[i].setBackground(new Color(255,225,224));
			legends[i].add(legendLabel[i]);
			legends[i].add(legendButton[i]);
		}

		JDialog legendDialog = new JDialog(frame,"LEGENDS");
		legendDialog.setLayout(new GridLayout(1,4));
		
		for (int i=0;i<legends.length;i++) legendDialog.add(legends[i]);
		
		
		legendDialog.pack();
		legendDialog.setResizable(false);
		legendDialog.setVisible(true);
	}

	public void paint(Graphics g)
	{
		x=y=20;
		if (selection=="GRAPHICAL") this.showAll(g);
		else this.drawExon(g);
	}
	
	private void drawExon(Graphics gr)
	{
		Graphics2D g = (Graphics2D) gr;
		x=y=10;
		
		g.setColor(Color.WHITE);
		g.fill3DRect(0,0,this.getWidth(),this.getHeight(),true);
		
		g.setColor(new Color(211,211,211));
		g.fill3DRect(0,0,this.getWidth(),120,true);
		
		g.setFont(new Font("URW Chancery L",Font.BOLD,40));
		g.setColor(new Color(75,0,130));
		g.drawString(referenceName,x+10,y+25);
		y+=35;
		x+=10;
		int sampleIndex=0, exonIndex=0;
		
		for (int j=0;j<reference.size();j++)
		{
			if(j%2==0)
			{
				heigth=50;
				
				width=referenceWidth.get(j);

				g.setColor(exonRGB);
				g.fill3DRect(x,y,width,heigth,true);

				g.setFont(nFont);
				g.setColor(eNum);
				g.drawString(""+reference.get(j),x+10,y+25);

				x+=width;
			}
			
			else
			{
				heigth=20; width=50;
				g.setColor(intronRGB);
				g.fill3DRect(x,y+15,width,heigth,true);
				
				g.setFont(nFont);
				g.setColor(Color.RED);
				g.drawString(""+reference.get(j),x+10,y+30);
				x+=50;
			}
			
		}
		
		y+=100;
		x=20;
		
		for (int i=0;i<sample.size();i++)
		{
			g.setFont(sFont);
			g.setColor(sNames);
			g.drawString(speciesNames.get(i),x,y+15);

			y+=25;

			for (int k=0;k<(sample.get(i).size());k++)
			{
				if(k%2==0)
				{
					heigth=50;
					width=widthTag.get(i).get(k);
					
					g.setColor(colorTag.get(i).get(k));
					
					g.fill3DRect(x,y,width,heigth,true);

					g.setFont(nFont);
					g.setColor(eNum);
					g.drawString(""+sample.get(i).get(k),x+5,y+25);
					x+=width;
				} 

				else
				{
					heigth=20; width=50;
					g.setColor(colorTag.get(i).get(k));
					g.fill3DRect(x,y+15,width,heigth,true);
					
					g.setFont(nFont);
					g.setColor(Color.RED);
					g.drawString(""+sample.get(i).get(k),x+5,y+30);
					
					x+=50;
				}
			}
			y+=70;
			x=20;
		}
	}
	
	private void addInfoTag()
	{
		int refExonCount = this.reference.size(), sampleCount = this.sample.size();
		int splittingCount=0, difference=0;
		

		int sampleExonCount;
		int refExon,sampleExon, splittedExon, splittedExon3;
		colorTag = new ArrayList<ArrayList<Color>>();
		widthTag = new ArrayList<ArrayList<Integer>>();
		referenceWidth = new ArrayList<Integer>();
		ArrayList<Color> indExonColor;
		ArrayList<Integer> indSampleWidth;
		int temp=0; int m=0;

		for(int i=0;i<refExonCount;i++) 
		{
			if(i%2==0) referenceWidth.add(80); 
			else referenceWidth.add(20);
		}
		
		int i,j,k;
		for(i=0;i<sampleCount;i++)
		{
			m=0; splittingCount=0;
			sampleExonCount = sample.get(i).size();

			indExonColor = new ArrayList<Color>();
			indSampleWidth = new ArrayList<Integer>();
			

			if(ifReferenceSmall(refExonCount,sampleExonCount))
			{
				for(j=0;j<refExonCount && m<sample.get(i).size();j++)
				{
					refExon = this.reference.get(j);

					sampleExon = this.sample.get(i).get(m);
					if((j%2)==0)
					{
						if(m+2<sample.get(i).size()) splittedExon = this.sample.get(i).get(m+2);
						else splittedExon=0;
						
						if(m+4<sample.get(i).size()) splittedExon3 = this.sample.get(i).get(m+4);
						else splittedExon3=0;

						if (similarExons(refExon,sampleExon))
						{
							indExonColor.add(exonRGB); 
							indSampleWidth.add(80);
							m++;
						}

						else if  (isExonSplitting2(refExon,sampleExon,splittedExon)) 
						{
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB); splittingCount++;
							
							indSampleWidth.add(79); indSampleWidth.add(20); 
							indSampleWidth.add(79);
							m+=3;
						}
						
						else if  (isExonSplitting3(refExon,sampleExon,splittedExon,splittedExon3)) 
						{
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB);
						
							splittingCount++;
							
							indSampleWidth.add(78); indSampleWidth.add(20); 
							indSampleWidth.add(78); indSampleWidth.add(20); 
							indSampleWidth.add(78);
							
							m+=5;
						}

						else
						{ 
							indExonColor.add(variedExonRGB); 
							indSampleWidth.add(80);
							m++;
						} 
					}
					else
					{ 
						indExonColor.add(intronRGB);
						indSampleWidth.add(20);
						m++;
					}
				}

				difference= ((sampleExonCount-refExonCount)-(splittingCount));
				int a=0;

				if(difference>0)
				{
					while(a!=(difference*2))
					{
						if(a%2==0)
						{ 
							indExonColor.add(intronRGB);
							indSampleWidth.add(20);
							m++;
						}
						else { indExonColor.add(exonRGB);  indSampleWidth.add(80); m++;}
						a++; 
					}
				}
				updateReferenceWidth(indSampleWidth);
				widthTag.add(indSampleWidth);
				colorTag.add(indExonColor);
			}

			else
			{
				for(j=0;j<sampleExonCount && m<sample.get(i).size();j++)
				{
					refExon = this.reference.get(j);

					sampleExon = this.sample.get(i).get(m);
					if((j%2)==0)
					{
						if(m+2<sample.get(i).size()) splittedExon = this.sample.get(i).get(m+2);
						else splittedExon=0;
						
						if(m+4<sample.get(i).size()) splittedExon3 = this.sample.get(i).get(m+4);
						else splittedExon3=0;

						if (similarExons(refExon,sampleExon))
						{
							indExonColor.add(exonRGB); 
							indSampleWidth.add(80);
							m++;
						}

						else if  (isExonSplitting2(refExon,sampleExon,splittedExon)) 
						{
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB);
							
							indSampleWidth.add(79); indSampleWidth.add(20); 
							indSampleWidth.add(79);
							m+=3;
						}
						
						else if  (isExonSplitting3(refExon,sampleExon,splittedExon,splittedExon3)) 
						{
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB); indExonColor.add(intronRGB);
							indExonColor.add(splittedExonRGB);
							
							indSampleWidth.add(78); indSampleWidth.add(20); 
							indSampleWidth.add(78); indSampleWidth.add(20); 
							indSampleWidth.add(78);
							m+=5;
						}

						else
						{ 
							indExonColor.add(variedExonRGB); 
							indSampleWidth.add(80);
							m++;
						}
					}
					else
					{ 
						indExonColor.add(intronRGB);
						indSampleWidth.add(20);
						m++; 
					}
				}
				updateReferenceWidth(indSampleWidth);
				widthTag.add(indSampleWidth);
				colorTag.add(indExonColor);
			}
		}
		updateWidthTag();
	}
	
	
	private void updateWidthTag()
	{
		ArrayList<Integer> update;
		for(int i=0;i<widthTag.size();i++)
		{
			 update = widthTag.get(i);
			 
			 int temp=0; int m=0;
			 for(int j=0;j<update.size();j++)
			 {
				if(referenceWidth.size()<=update.size())
				{
					for(int k=0;k<referenceWidth.size();k++)
					{
						if(m<update.size())
						{
							if(referenceWidth.get(k)==210 && update.get(m)!=79) 
							{
								update.set(m,210);
								temp+=2;
							}
							
							else if(referenceWidth.get(k)==335 && update.get(m)!=78) 
							{
								update.set(m,335);
								temp+=2;
							}
							
							
							else if (update.get(m)==79) {m+=3; k++;} 
							
							else if (update.get(m)==78) {m+=5; k++;} 
						
						}
						m++;
					}
				}
				
				else
				{
					for(int k=0;k<update.size();k++)
					{
						if(m<update.size())
						{
							if(referenceWidth.get(k)==210 && update.get(m)!=79) 
							{
								update.set(m,210);
								temp+=2;
							}
							
							else if(referenceWidth.get(k)==335 && update.get(m)!=78) 
							{
								update.set(m,335);
								temp+=2;
							}
							
							
							else if (update.get(m)==79) {m+=3; k++;} 
							
							else if (update.get(m)==78) {m+=5; k++;}
						}
						m++;
					}
				}
			 }
			 widthTag.set(i,update);
		}
		
	}
	
	private void updateReferenceWidth(ArrayList<Integer> indSampleWidth)
	{
		int temp=0; int j=0;
		if(referenceWidth.size()<=indSampleWidth.size()) 
		{
			for(int i=0;i<referenceWidth.size();i++)
			{
				if(j<indSampleWidth.size())
				{
					if(indSampleWidth.get(j)==79)
					{
						referenceWidth.set(i,210);
						j+=3;
						i++;
					}
					
					else if(indSampleWidth.get(j)==78)
					{
						referenceWidth.set(i,335);
						j+=5;
						i++;
					}
				}
				j++;
				
			}
		}
		else
		{
			for(int i=0;i<indSampleWidth.size();i++)
			{
				if(j<indSampleWidth.size())
				{
					if(indSampleWidth.get(j)==79)
					{
						referenceWidth.set(i,210);
						j+=3;
						i++;
					}
					
					else if(indSampleWidth.get(j)==78)
					{
						referenceWidth.set(i,335);
						j+=5;
						i++;
					}
				}
				j++;
			}
		}	
	}
	
	private boolean ifReferenceSmall(int refNum, int sampleNum) {return refNum<sampleNum; }

	private boolean isExonSplitting2(int refExon, int sampleExon, int splittedExon) 
		{ return (!((similarExons(refExon,sampleExon))) && (refExon==(sampleExon+splittedExon))); }
		
	private boolean isExonSplitting3(int refExon, int sampleExon, int splittedExon, int splittedExon3) 
		{ return (!((similarExons(refExon,sampleExon))) && (refExon==(sampleExon+splittedExon+splittedExon3))); }

	private boolean similarExons(int refExon, int sampleExon) { return (((refExon-sampleExon)>=-10) && ((refExon-sampleExon)<=10)) ; }

	private void showAll(Graphics g)
	{
		for (int i=0;i<speciesNames.size();i++)
		{
			g.setFont(sFont);
			g.setColor(sNames);
			g.drawString(speciesNames.get(i),x,y+25);

			y+=35;

			for (int j=0;j<(exonLength.get(i).size());j++)
			{
				if((j%2==0))
				{
					heigth=50;
					width=getWidhtFor(exonLength.get(i).get(j));


					g.setColor(exon);
					g.fillRect(x,y,width,heigth);

					g.setFont(nFont);
					g.setColor(eNum);
					g.drawString(""+exonLength.get(i).get(j),x+5,y+25);

					x+=width;
				}

				else
				{
					heigth=20; width=50;
					g.setColor(intron);

					g.fillRect(x,y+15,width,heigth);
					
					g.setFont(nFont);
					g.setColor(Color.RED);
					g.drawString(""+exonLength.get(i).get(j),x+5,y+30);

					x+=50;
				}
			}
			y+=70;
			x=20; 
		}
	}

	private int getWidhtFor(int var)
	{
		
		if(var<100) return 30;
		else if(var<200) return 60;
		else if(var<300) return 90;
		else if(var<400) return 110;
		else if(var<500) return 140;
		else if(var<600) return 170;
		else if(var<700) return 200;
		else if(var<800) return 230;
		else if(var<900) return 260;

		else return 300;
	}
}

package layout;

import java.io.BufferedReader;
//import java.io.ByteArrayOutputStream;
import java.io.File;
//import java.io.FileNotFoundException;
//import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphController;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.Node;
import org.gephi.graph.api.NodeData;
import org.gephi.io.exporter.api.ExportController;
import org.gephi.io.exporter.spi.CharacterExporter;
import org.gephi.io.exporter.spi.GraphExporter;
//import org.gephi.io.exporter.spi.CharacterExporter;
//import org.gephi.io.exporter.spi.Exporter;
//import org.gephi.io.exporter.spi.GraphExporter;
import org.gephi.io.importer.api.Container;
import org.gephi.io.importer.api.ContainerLoader;
import org.gephi.io.importer.api.EdgeDefault;
import org.gephi.io.importer.api.ImportController;
import org.gephi.io.importer.spi.FileImporter;
import org.gephi.io.processor.plugin.DefaultProcessor;
//import org.gephi.layout.plugin.force.StepDisplacement;
import org.gephi.layout.plugin.AutoLayout;
import org.gephi.layout.plugin.force.yifanHu.YifanHu;
import org.gephi.layout.plugin.force.yifanHu.YifanHuLayout;
import org.gephi.layout.plugin.forceAtlas2.ForceAtlas2;
import org.gephi.layout.plugin.forceAtlas2.ForceAtlas2Builder;
import org.gephi.layout.plugin.multilevel.MaximalMatchingCoarsening;
import org.gephi.layout.plugin.multilevel.MultiLevelLayout;
import org.gephi.layout.plugin.multilevel.MultiLevelLayout;
import org.gephi.layout.plugin.multilevel.YifanHuMultiLevel;
import org.gephi.layout.spi.Layout;
import org.gephi.layout.spi.LayoutProperty;
//import org.gephi.layout.spi.LayoutBuilder;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.openide.util.Lookup;


//import com.itextpdf.text.PageSize;

public class ImportExport {

	public ImportExport() {
		// TODO Auto-generated constructor stub
	}

	public void script(String fileName) {
		// Init a project - and therefore a workspace
		ProjectController pc = Lookup.getDefault().lookup(
				ProjectController.class);
		pc.newProject();
		Workspace workspace = pc.getCurrentWorkspace();

		// Get controllers and models
		ImportController importController = Lookup.getDefault().lookup(
				ImportController.class);

		// Import file
		Container container;
		
		//Gephi toolkit writes to stdout for processing call. can't have that.
		PrintStream out = System.out;
		System.setOut(System.err);
		try {
			try {

				//File file=new File("/Users/anwarren/projects/git_repos/cid_work/figfam_assembly/patric_example/patric_test.gexf");

				//this.testFile(file);
				//container = importController.importFile(file);
				FileImporter fileImporter = importController.getFileImporter(".gexf");
				//container = importController.importFile(file, fileImporter);
				container = importController.importFile(System.in, fileImporter);
				
				if (container == null) {
					System.err.println("container is null");
					return ;
				}
				ContainerLoader loader = container.getLoader();

				loader.setEdgeDefault(EdgeDefault.UNDIRECTED); // Force DIRECTED

				container.setAllowAutoNode(true); // Don't create missing nodes

			} catch (Exception ex) {
				ex.printStackTrace();
				
				return;
			}

			// Append imported data to GraphAPI
			importController.process(container, new DefaultProcessor(), workspace);

			// Get graph model of current workspace
			GraphModel graphModel = Lookup.getDefault()
					.lookup(GraphController.class).getModel();

			//run YifanMultiLevel and ForceAtlas2
			panacondaLayout(graphModel);
		} finally {
		    System.setOut(out);
		}
		

		//String output_file="test.layout.gexf";

		
		
		// Export full graph
		ExportController ec = Lookup.getDefault()
				.lookup(ExportController.class);
		GraphExporter exporter = (GraphExporter) ec.getExporter("gexf"); 
		//try {
			StringWriter stringWriter = new StringWriter();
			ec.exportWriter(stringWriter, (CharacterExporter) exporter);
			System.out.println(stringWriter.toString());
			//ec.exportStream(System.out, exporter);
			//ec.exportFile(new File(output_file));
		//} catch (IOException ex) {
			//ex.printStackTrace();
		//	return;
		//}
		
		/*

		// Export only visible graph
		GraphExporter exporter = (GraphExporter) ec.getExporter("gexf"); // Get GEXF exporter
																			
		exporter.setExportVisible(true); // Only exports the visible (filtered) graph
		exporter.setWorkspace(workspace);
		try {
			ec.exportFile(new File("visible_graph.gexf"), exporter);
		} catch (IOException ex) {
			ex.printStackTrace();
			return;
		}

		// Export to Writer
		Exporter exporterGraphML = ec.getExporter("graphml"); // Get GraphML exporter
		exporterGraphML.setWorkspace(workspace);
		StringWriter stringWriter = new StringWriter();
		ec.exportWriter(stringWriter, (CharacterExporter) exporterGraphML);
		// System.out.println(stringWriter.toString()); //Uncomment this line
		 *
		 */

	}

	public static void main(String[] args) {
		//if(args.length<1){
		//	System.out.println(">java -jar gexf_layout.jar example.gexf");
		//	System.exit(0);
		//}
		ImportExport run = new ImportExport();
		//run.script((String)args[0]);
		run.script(null);

	}
	

	/**YifanHuMultiLevel
	 * @param Quadtree Max Level 10, 
	 * Theta 1.2, 
	 * Minimum level size 3,
	 * Minimum coarsening rate 0.75, 
	 *  Step ratio 0.97, 
	 *  Optimal Distance 100
	 */
	/**ForceAtlas2
	Threads=2, 
	Prevent Overlap = false, 
	Edge Weight Influence 1.0, 
	Scaling 2.0, 
	Gravity 1.0, 
	Tolerance 0.1, 
	Approximate Repulsion = true, 
	Approximation 1.2 
	**/
	private int resolveThreadCount() {
		String prop = System.getProperty("panaconda.threads");
		if (prop != null && !prop.trim().isEmpty()) {
			try {
				int parsed = Integer.parseInt(prop.trim());
				if (parsed >= 1) {
					return Math.min(8, parsed);
				}
			} catch (NumberFormatException e) {
				// ignore invalid property and fall back to runtime detection
			}
		}
		int avail = Runtime.getRuntime().availableProcessors();
		return Math.max(1, Math.min(4, avail));
	}

	/**
	 * Counts node pairs closer than (size_u + size_v) * clearanceFactor in O(N) expected time
	 * using a 2D spatial hash grid so Stage 3 de-occlusion converges deterministically across hardware.
	 */
	private int countCloseNodePairs(GraphModel graphModel, float clearanceFactor) {
		if (graphModel == null || graphModel.getGraph() == null) {
			return 0;
		}
		Graph graph = graphModel.getGraph();
		graph.readLock();
		Node[] nodes;
		try {
			nodes = graph.getNodes().toArray();
		} finally {
			graph.readUnlock();
		}
		int n = nodes.length;
		if (n <= 1) {
			return 0;
		}

		float[] xs = new float[n];
		float[] ys = new float[n];
		float[] rs = new float[n];
		float maxR = 10.0f;
		for (int i = 0; i < n; i++) {
			NodeData nd = nodes[i].getNodeData();
			xs[i] = nd.x();
			ys[i] = nd.y();
			float sz = nd.getSize();
			if (sz <= 0.0f) {
				sz = 10.0f;
			}
			rs[i] = sz;
			if (sz > maxR) {
				maxR = sz;
			}
		}

		float cellSize = Math.max(1.0f, 2.0f * maxR * clearanceFactor);
		Map<Long, List<Integer>> grid = new HashMap<Long, List<Integer>>(n * 2);
		for (int i = 0; i < n; i++) {
			int gx = (int) Math.floor(xs[i] / cellSize);
			int gy = (int) Math.floor(ys[i] / cellSize);
			long key = (((long) gx) << 32) ^ (gy & 0xffffffffL);
			List<Integer> cell = grid.get(key);
			if (cell == null) {
				cell = new ArrayList<Integer>(4);
				grid.put(key, cell);
			}
			cell.add(Integer.valueOf(i));
		}

		int closePairs = 0;
		for (int i = 0; i < n; i++) {
			int gx = (int) Math.floor(xs[i] / cellSize);
			int gy = (int) Math.floor(ys[i] / cellSize);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					long nKey = (((long) (gx + dx)) << 32) ^ ((gy + dy) & 0xffffffffL);
					List<Integer> bucket = grid.get(nKey);
					if (bucket == null) {
						continue;
					}
					for (int bi = 0, bLen = bucket.size(); bi < bLen; bi++) {
						int j = bucket.get(bi).intValue();
						if (j <= i) {
							continue;
						}
						float minAllowed = (rs[i] + rs[j]) * clearanceFactor;
						float ddx = xs[i] - xs[j];
						if (Math.abs(ddx) >= minAllowed) {
							continue;
						}
						float ddy = ys[i] - ys[j];
						if (Math.abs(ddy) >= minAllowed) {
							continue;
						}
						if ((ddx * ddx + ddy * ddy) < (minAllowed * minAllowed)) {
							closePairs++;
						}
					}
				}
			}
		}
		return closePairs;
	}

	public void panacondaLayout(GraphModel graphModel) {
		int nodeCount = (graphModel != null && graphModel.getGraph() != null) ? graphModel.getGraph().getNodeCount() : 0;
		int workerThreads = resolveThreadCount();

		// Deterministic hardware-invariant iteration budgets (replaces wall-clock AutoLayout timers)
		int maxYifanSteps = 5000;
		int stage2Steps = (nodeCount <= 500) ? 350 : ((nodeCount <= 6000) ? 750 : 500);
		boolean stage3BarnesHut = (nodeCount > 6000);
		int minStage3Steps = (nodeCount <= 500) ? 80 : 140;
		int maxStage3Steps = stage3BarnesHut ? 550 : 650;

		YifanHuMultiLevel yfumulti = new YifanHuMultiLevel();
		MaximalMatchingCoarsening coarsening = new MaximalMatchingCoarsening();
		MultiLevelLayout firstlayout = new MultiLevelLayout(yfumulti, coarsening);
		firstlayout.setGraphModel(graphModel);
		firstlayout.resetPropertiesValues();
		firstlayout.setQuadTreeMaxLevel(20);
		firstlayout.setBarnesHutTheta(1.2f);
		firstlayout.setMinSize(3);
		firstlayout.setMinCoarseningRate(0.75d);
		firstlayout.setStepRatio(0.97f);
		firstlayout.setOptimalDistance(100f);
		LayoutProperty stuff[] = firstlayout.getProperties();

		ForceAtlas2 secondlayout = new ForceAtlas2(null);
		secondlayout.setGraphModel(graphModel);
		secondlayout.resetPropertiesValues();
		secondlayout.setThreadsCount(workerThreads);
		secondlayout.setEdgeWeightInfluence(0.1);
		secondlayout.setScalingRatio(3.0);
		secondlayout.setGravity(1.0);
		secondlayout.setJitterTolerance(1d);
		secondlayout.setBarnesHutOptimize(true);
		secondlayout.setBarnesHutTheta(1.2);
		secondlayout.setAdjustSizes(false);

		ForceAtlas2 thirdlayout = new ForceAtlas2(null);
		thirdlayout.setGraphModel(graphModel);
		thirdlayout.resetPropertiesValues();
		thirdlayout.setAdjustSizes(true);
		thirdlayout.setThreadsCount(workerThreads);
		thirdlayout.setEdgeWeightInfluence(0.1);
		thirdlayout.setScalingRatio(3.0);
		thirdlayout.setGravity(1.0);
		thirdlayout.setJitterTolerance(1d);
		thirdlayout.setBarnesHutOptimize(stage3BarnesHut);
		thirdlayout.setBarnesHutTheta(stage3BarnesHut ? 0.9 : 1.2);

		// Stage 1: YifanHu Multilevel coarsening & refinement until natural hierarchy convergence
		int yifanSteps = 0;
		firstlayout.initAlgo();
		try {
			while (yifanSteps < maxYifanSteps && firstlayout.canAlgo()) {
				firstlayout.goAlgo();
				yifanSteps++;
			}
		} catch (NullPointerException e) {
			// Gephi Toolkit MultiLevelLayout throws NPE upon exiting final coarsening level
		} finally {
			firstlayout.endAlgo();
		}

		// Stage 2: ForceAtlas2 global relaxation (fixed deterministic iteration count)
		int s2Steps = 0;
		secondlayout.initAlgo();
		try {
			while (s2Steps < stage2Steps && secondlayout.canAlgo()) {
				secondlayout.goAlgo();
				s2Steps++;
			}
		} finally {
			secondlayout.endAlgo();
		}

		// Stage 3: ForceAtlas2 anti-collision de-occlusion (deterministic iterations with zero-overlap early exit)
		int s3Steps = 0;
		int remainingClose = -1;
		thirdlayout.initAlgo();
		try {
			while (s3Steps < maxStage3Steps && thirdlayout.canAlgo()) {
				thirdlayout.goAlgo();
				s3Steps++;
				if (s3Steps >= minStage3Steps && ((s3Steps - minStage3Steps) % 25 == 0 || s3Steps == maxStage3Steps)) {
					remainingClose = countCloseNodePairs(graphModel, 1.05f);
					if (remainingClose == 0) {
						break;
					}
				}
			}
		} finally {
			thirdlayout.endAlgo();
		}

		if (remainingClose < 0) {
			remainingClose = countCloseNodePairs(graphModel, 1.0f);
		}
		System.err.println(
			"# panacondaLayout complete: nodes=" + nodeCount
			+ " threads=" + workerThreads
			+ " steps=" + yifanSteps + "/" + s2Steps + "/" + s3Steps
			+ " stage3BarnesHut=" + stage3BarnesHut
			+ " closePairs=" + remainingClose
		);
	}

	
	/*public void yifanHuLayout(GraphModel graphModel){ 
		YifanHuLayout layout = new YifanHuLayout(null, new StepDisplacement(1f));
		layout.setGraphModel(graphModel);
		layout.resetPropertiesValues();
		layout.setQuadTreeMaxLevel(10);
		layout.setBarnesHutTheta(1.2f);
		// layout.setInitialStep(3f);
		layout.setStepRatio(0.77f);
		layout.setOptimalDistance(100f);
		layout.initAlgo();
		for (int i = 0; i < 10 && layout.canAlgo(); i++) {
			layout.goAlgo();
		}
		layout.endAlgo();
	}*/
	
	/**
	Threads=2, 
	Prevent Overlap = false, 
	Edge Weight Influence 1.0, 
	Scaling 2.0, 
	Gravity 1.0, 
	Tolerance 0.1, 
	Approximate Repulsion = true, 
	Approximation 1.2 
	**/
	public void forceAtlas2A(GraphModel graphModel){
		ForceAtlas2Builder builder=new ForceAtlas2Builder();
		ForceAtlas2 fAtlas=new ForceAtlas2(builder);
		fAtlas.setGraphModel(graphModel);
		fAtlas.resetPropertiesValues();
		fAtlas.setAdjustSizes(true);
		fAtlas.setThreadsCount(2);
		fAtlas.setOutboundAttractionDistribution(false);
		fAtlas.setEdgeWeightInfluence(1.0);
		fAtlas.setScalingRatio(2.0);
		fAtlas.setGravity(1.0);
		fAtlas.setJitterTolerance(0.1);
		fAtlas.initAlgo();
		if(fAtlas.canAlgo()) {
			fAtlas.goAlgo();
		}
		fAtlas.endAlgo();
	}
	
	

	/**
	Threads 2, 
	Prevent Overlap = true, 
	Edge Weight Influence 1.0, 
	Scaling 2.0, 
	Gravity 1.0, 
	Tolerance 0.1, 
	Approximate Repulsion = false,
	Approximation 1.2
	**/
	public void forceAtlas2B(GraphModel graphModel){
		ForceAtlas2Builder builder=new ForceAtlas2Builder();
		ForceAtlas2 fAtlas=new ForceAtlas2(builder);
		fAtlas.setGraphModel(graphModel);
		fAtlas.resetPropertiesValues();
		fAtlas.setAdjustSizes(true);
		fAtlas.setThreadsCount(2);
		fAtlas.setOutboundAttractionDistribution(true);
		fAtlas.setGravity(1.0);
		fAtlas.setEdgeWeightInfluence(1.0);
		fAtlas.setScalingRatio(2.0);
		fAtlas.setJitterTolerance(0.1);
		fAtlas.initAlgo();
		if(fAtlas.canAlgo()) {
			fAtlas.goAlgo();
		}
		fAtlas.endAlgo();
	}
	
	
	public void testFile(File file) throws IOException {
		FileReader fr = new FileReader(file);
		BufferedReader br = new BufferedReader(fr);
		String line = br.readLine();
		int c = 1;
		while (line != null && c < 10) {
			System.out.println(line);
			line = br.readLine();
			c++;
		}
		fr.close();
		br.close();
	}

}

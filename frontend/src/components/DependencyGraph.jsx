import { Background, Controls, MiniMap, ReactFlow } from '@xyflow/react';
import '@xyflow/react/dist/style.css';

const palette = { controller: '#7c3aed', service: '#2563eb', repository: '#db2777', entity: '#059669', class: '#475569' };

export default function DependencyGraph({ graph }) {
  const nodes = graph.nodes.map((node, index) => ({ id: node.id, position: { x: (index % 4) * 220, y: Math.floor(index / 4) * 130 }, data: { label: node.label }, style: { background: palette[node.type] || palette.class, color: '#fff', border: 0, borderRadius: 8, padding: 10, width: 160, opacity: node.external ? .72 : 1 } }));
  const edges = graph.edges.map((edge) => ({ id: edge.id, source: edge.source, target: edge.target, label: edge.relationship, animated: false }));
  return <section className="graph-card"><h3>Dependency Graph</h3><p>Classes are linked where imports, fields, or constructor injection establish a dependency.</p><div className="graph"><ReactFlow nodes={nodes} edges={edges} fitView><Background /><Controls /><MiniMap /></ReactFlow></div></section>;
}
